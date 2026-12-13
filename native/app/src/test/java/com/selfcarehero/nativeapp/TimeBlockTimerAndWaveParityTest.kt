package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.UnplannedTimeLog
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TimeBlockTimerAndWaveParityTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(
            File("native/app"),
            File("."),
            File("app"),
            File("../app")
        )
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app from ${File("").absolutePath}")
    }

    private fun resolveRepoRoot(): File {
        val candidates = listOf(File("."), File(".."), File("../.."))
        return candidates.firstOrNull { File(it, "tests/fixtures/timeblocking-contract-v25.json").exists() }
            ?: resolveNativeAppDir().canonicalFile.parentFile?.parentFile
            ?: File(".")
    }

    @Test
    fun timerEngineTracksWorkRestPauseOvertimeInterruptionsRestartRecoveryAndFinalize() {
        val t0 = 1_764_842_000_000L
        val started = TimeBlockTimerEngine.startSession(
            linkedBlockId = "blk_1",
            title = "Deep Focus",
            category = "deep-work",
            targetWorkMinutes = 25,
            shortRestMinutes = 5,
            variant = "standard",
            nowEpochMs = t0
        )
        assertEquals("work", started.phase)

        // 10m of pure work
        val after10m = TimeBlockTimerEngine.computeSnapshot(started, nowEpochMs = t0 + 600_000L)
        assertEquals(600, after10m.workSeconds)
        assertEquals(0, after10m.pausedSeconds)
        assertEquals(900, after10m.remainingSeconds)
        assertFalse(after10m.isOvertime)

        // Pause for 5m -> paused time must NOT count as work time
        val paused = TimeBlockTimerEngine.pauseSession(started, nowEpochMs = t0 + 600_000L)
        assertEquals("paused", paused.phase)
        val duringPause = TimeBlockTimerEngine.computeSnapshot(paused, nowEpochMs = t0 + 900_000L)
        assertEquals(600, duringPause.workSeconds)
        assertEquals(300, duringPause.pausedSeconds)

        // Log interruption & resume back to work
        val interrupted = TimeBlockTimerEngine.logInterruption(paused, "Doorbell", pauseTimer = true, nowEpochMs = t0 + 900_000L)
        assertEquals(1, interrupted.interruptionsCount)
        assertEquals(listOf("Doorbell"), interrupted.interruptionLog)

        val resumed = TimeBlockTimerEngine.resumeSession(interrupted, nowEpochMs = t0 + 900_000L)
        assertEquals("work", resumed.phase)

        // Transition to rest, then pause during rest and ensure resume returns to short_rest
        val resting = TimeBlockTimerEngine.startRestPhase(resumed, restKind = "short_rest", restMinutes = 5, nowEpochMs = t0 + 1_200_000L)
        assertEquals("short_rest", resting.phase)
        val pausedRest = TimeBlockTimerEngine.pauseSession(resting, nowEpochMs = t0 + 1_260_000L)
        val resumedRest = TimeBlockTimerEngine.resumeSession(pausedRest, nowEpochMs = t0 + 1_320_000L)
        assertEquals("short_rest", resumedRest.phase)

        // Back to work + explicit +5m extension
        val workAgain = TimeBlockTimerEngine.resumeWorkFromRest(resumedRest, nowEpochMs = t0 + 1_320_000L)
        val extended = TimeBlockTimerEngine.extendWorkSession(workAgain, extraMinutes = 5, nowEpochMs = t0 + 1_320_000L)
        assertEquals(5, extended.extensionMinutesTotal)
        assertEquals(30 * 60, extended.targetWorkSeconds)

        // Smaller minimum variant swap
        val minimized = TimeBlockTimerEngine.switchToSmallerVersion(extended, smallerMinutes = 15, smallerTitle = "Minimum step", nowEpochMs = t0 + 1_320_000L)
        assertEquals("minimum", minimized.activeVariant)
        assertEquals("Minimum step", minimized.title)
        assertEquals(15 * 60, minimized.targetWorkSeconds)

        // Process-death recovery handles elapsed wall-clock delta safely
        val recovered = TimeBlockTimerEngine.recoverSessionAfterRestart(minimized, nowEpochMs = t0 + 1_920_000L)
        assertNotNull(recovered)
        assertTrue(recovered!!.recoveredFromRestart)
        assertNull(TimeBlockTimerEngine.recoverSessionAfterRestart(null, t0))

        // Finalize produces accurate summary
        val summary = TimeBlockTimerEngine.finalizeSession(recovered, nowEpochMs = t0 + 1_920_000L)
        assertEquals("blk_1", summary.linkedBlockId)
        assertTrue(summary.actualWorkMinutes > 0)
        assertEquals("overran", summary.outcome)
    }

    @Test
    fun contractFixtureV25WaveDialBuffersMidnightSplitRecoveryAndPastValidationMatchParity() {
        val repoRoot = resolveRepoRoot()
        val fixtureFile = File(repoRoot, "tests/fixtures/timeblocking-contract-v25.json")
        assertTrue("Expected timeblocking-contract-v25.json", fixtureFile.exists())
        val fixture = Json.parseToJsonElement(fixtureFile.readText()).jsonObject

        val todayStr = fixture["todayStr"]!!.jsonPrimitive.content
        val nowMinutes = fixture["nowMinutes"]!!.jsonPrimitive.int
        val nowEpochMs = fixture["nowEpochMs"]!!.jsonPrimitive.long
        val states = fixture["states"]!!.jsonObject

        // Timer fixture states round-trip cleanly
        val timerActiveJson = states["timer_active"]!!.jsonObject["session"].toString()
        val activeSnap = TimeBlockTimerEngine.computeSnapshot(
            SanctuaryJson.decodeFromString(timerActiveJson),
            nowEpochMs = nowEpochMs
        )
        assertEquals("work", activeSnap.phase)
        assertEquals(600, activeSnap.workSeconds)

        val timerPausedJson = states["timer_paused"]!!.jsonObject["session"].toString()
        val pausedSnap = TimeBlockTimerEngine.computeSnapshot(
            SanctuaryJson.decodeFromString(timerPausedJson),
            nowEpochMs = nowEpochMs
        )
        assertEquals("paused", pausedSnap.phase)
        assertEquals(240, pausedSnap.pausedSeconds)

        val timerRestJson = states["timer_rest"]!!.jsonObject["session"].toString()
        val restSnap = TimeBlockTimerEngine.computeSnapshot(
            SanctuaryJson.decodeFromString(timerRestJson),
            nowEpochMs = nowEpochMs
        )
        assertEquals("short_rest", restSnap.phase)
        assertEquals(180, restSnap.restSeconds)

        // Wave & Dial projection + midnight split + conflict + flexible + buffers
        val sampleBlocks = listOf(
            SanctuaryJson.decodeFromString<TimeBlockTask>(states["current"]!!.jsonObject["tasks"]!!.jsonArray[0].toString()),
            SanctuaryJson.decodeFromString<TimeBlockTask>(states["next"]!!.jsonObject["tasks"]!!.jsonArray[0].toString()),
            SanctuaryJson.decodeFromString<TimeBlockTask>(states["later"]!!.jsonObject["tasks"]!!.jsonArray[0].toString()),
            SanctuaryJson.decodeFromString<TimeBlockTask>(states["buffer_protected"]!!.jsonObject["tasks"]!!.jsonArray[0].toString()),
            SanctuaryJson.decodeFromString<TimeBlockTask>(states["buffer_flexible"]!!.jsonObject["tasks"]!!.jsonArray[0].toString()),
            SanctuaryJson.decodeFromString<TimeBlockTask>(states["flexible_window"]!!.jsonObject["tasks"]!!.jsonArray[0].toString()),
            TimeBlockTask(
                id = "midnight_1",
                title = "Late Wind-down",
                date = todayStr,
                scheduledTime = "23:30",
                estimatedDurationMinutes = 60,
                inTimeline = true
            )
        )

        val projection = TimeBlockLifecycleEngine.buildWaveAndDialProjection(
            tasks = sampleBlocks,
            selectedDate = todayStr,
            todayStr = todayStr,
            nowMinutes = nowMinutes
        )
        assertEquals("fx_current_1", projection.timeline.focalBlock?.block?.id)
        assertTrue(projection.dialSlices.any { it.isProtectedRecovery })
        assertTrue(projection.dialSlices.any { it.isMidnightContinuation })

        // Split, resize, duplicate, copyDayPlan, recovery adaptation, pause/retire
        val split = TimeBlockLifecycleEngine.splitTimeBlock(sampleBlocks, "fx_current_1", nowMs = nowEpochMs)
        assertEquals(sampleBlocks.size + 1, split.size)
        assertTrue(split.any { it.title.endsWith("(Part 1)") } && split.any { it.title.endsWith("(Part 2)") })

        val nextDay = "2026-12-05"
        val (copied, addedCount) = TimeBlockLifecycleEngine.copyDayPlan(sampleBlocks, todayStr, nextDay, nowMs = nowEpochMs)
        assertTrue(addedCount > 0)
        val (_, dedupCount) = TimeBlockLifecycleEngine.copyDayPlan(copied, todayStr, nextDay, nowMs = nowEpochMs)
        assertEquals(0, dedupCount)

        val (afterRecovery, recBlock) = TimeBlockLifecycleEngine.createRecoveryAdaptationBlock(
            tasks = sampleBlocks,
            sourceBlockId = "fx_next_1",
            useMinimumVariant = true,
            nowTimeStr = "10:15",
            todayStr = todayStr,
            nowMs = nowEpochMs
        )
        assertNotNull(recBlock)
        assertEquals("recovery", recBlock!!.origin)
        assertEquals("fx_next_1", recBlock.adaptedFromBlockId)
        assertEquals("replaced", afterRecovery.first { it.id == "fx_next_1" }.outcome)

        val retired = TimeBlockLifecycleEngine.pauseOrRetirePlanBlock(afterRecovery, "fx_later_1", "retire", "Low battery")
        assertEquals("retired", retired.first { it.id == "fx_later_1" }.status)

        // Past-time validation from offline_validation fixture
        val offlineVal = states["offline_validation"]!!.jsonObject
        offlineVal["invalidPastLogDrafts"]!!.jsonArray.forEach { rawEl ->
            val obj = rawEl.jsonObject
            val draft = TimeBlockLifecycleEngine.PastTimeLogDraft(
                title = obj["title"]!!.jsonPrimitive.content,
                timePrecision = obj["timePrecision"]!!.jsonPrimitive.content,
                startTime = obj["startTime"]?.jsonPrimitive?.content.orEmpty(),
                endTime = obj["endTime"]?.jsonPrimitive?.content.orEmpty(),
                durationMinutes = obj["durationMinutes"]!!.jsonPrimitive.int,
                partialCompletionPercent = obj["partialCompletionPercent"]?.jsonPrimitive?.int
            )
            assertNotNull("Expected validation error for $draft", TimeBlockLifecycleEngine.validatePastTimeLogDraft(draft))
        }

        // Exact + approximate past logs normalization & review insights summary
        val exactLog = SanctuaryJson.decodeFromString<UnplannedTimeLog>(
            states["past_exact"]!!.jsonObject["pastLogs"]!!.jsonArray[0].toString()
        )
        val approxLog = SanctuaryJson.decodeFromString<UnplannedTimeLog>(
            states["past_approximate"]!!.jsonObject["pastLogs"]!!.jsonArray[0].toString()
        )
        val normLogs = TimeBlockLifecycleEngine.normalizePastTimeLogs(listOf(exactLog, approxLog), todayStr)
        assertEquals(2, normLogs.size)

        val summary = TimeBlockingAnalytics.computeReviewInsightsSummary(
            tasks = afterRecovery,
            pastLogs = normLogs,
            dateStr = todayStr,
            todayStr = todayStr,
            nowMinutes = nowMinutes
        )
        assertEquals(1, summary.exactLogsCount)
        assertEquals(1, summary.approximateLogsCount)
        assertTrue(summary.frictionPatterns.isNotEmpty())
        assertTrue(summary.nextAdjustments.contains("Reserve 30m afternoon buffer"))
        assertTrue(summary.energyPairs.any { it.before == "Steady" && it.after == "High" })
    }
}
