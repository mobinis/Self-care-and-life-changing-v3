package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.UnplannedTimeLog
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TimeBlockTimerAndWaveParityTest {

    private fun resolveFixtureFile(): File {
        val candidates = listOf(
            File("tests/fixtures/timeblocking-contract-v25.json"),
            File("../tests/fixtures/timeblocking-contract-v25.json"),
            File("../../tests/fixtures/timeblocking-contract-v25.json")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Unable to locate tests/fixtures/timeblocking-contract-v25.json from ${File("").absolutePath}")
    }

    private fun resolveNativeSrcFile(relPath: String): File {
        val candidates = listOf(
            File("native/$relPath"),
            File(relPath),
            File("../$relPath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Unable to locate $relPath from ${File("").absolutePath}")
    }

    @Test
    fun timerEngineSeparatesWorkPausedAndRestDeterministicallyWithoutAutoExtension() {
        val t0 = 1_764_840_000_000L
        var session = TimeBlockTimerEngine.startSession(
            linkedBlockId = "b_work",
            title = "Deep Spec",
            targetWorkMinutes = 25,
            shortRestMinutes = 5,
            variant = "standard",
            nowEpochMs = t0
        )
        assertEquals("work", session.phase)
        assertEquals(1500, session.targetWorkSeconds)

        // 10m work elapsed via monotonic delta even if wall clock jumped backward
        session = TimeBlockTimerEngine.pauseSession(
            session = session,
            nowEpochMs = t0 + 60_000L,
            monotonicElapsedDeltaSeconds = 600
        )
        assertEquals("paused", session.phase)
        assertEquals(600, session.accumulatedWorkSeconds)
        assertEquals(0, session.accumulatedPausedSeconds)

        // 3m paused must NOT add to workSeconds
        val pausedSnap = TimeBlockTimerEngine.computeSnapshot(
            session = session,
            nowEpochMs = t0 + 240_000L,
            monotonicElapsedDeltaSeconds = 180
        )
        assertEquals(600, pausedSnap.workSeconds)
        assertEquals(180, pausedSnap.pausedSeconds)
        assertEquals(0, pausedSnap.restSeconds)
        assertEquals(900, pausedSnap.remainingSeconds)
        assertFalse(pausedSnap.isOvertime)

        // Resume -> log interruption -> verify pause & log count
        session = TimeBlockTimerEngine.resumeSession(session, nowEpochMs = t0 + 240_000L, monotonicElapsedDeltaSeconds = 180)
        assertEquals(180, session.accumulatedPausedSeconds)
        session = TimeBlockTimerEngine.logInterruption(session, "Urgent call", pauseTimer = true, nowEpochMs = t0 + 300_000L, monotonicElapsedDeltaSeconds = 60)
        assertEquals(1, session.interruptionsCount)
        assertEquals("paused", session.phase)
        assertEquals(660, session.accumulatedWorkSeconds)

        // Rest phase separated cleanly
        session = TimeBlockTimerEngine.startRestPhase(session, restKind = "short_rest", restMinutes = 5, nowEpochMs = t0 + 360_000L, monotonicElapsedDeltaSeconds = 60)
        assertEquals("short_rest", session.phase)
        assertEquals(240, session.accumulatedPausedSeconds)

        session = TimeBlockTimerEngine.resumeWorkFromRest(session, nowEpochMs = t0 + 660_000L, monotonicElapsedDeltaSeconds = 300)
        assertEquals("work", session.phase)
        assertEquals(300, session.accumulatedRestSeconds)

        // Explicit +10m extension only changes target when explicitly triggered
        session = TimeBlockTimerEngine.extendWorkSession(session, extraMinutes = 10, nowEpochMs = t0 + 660_000L, monotonicElapsedDeltaSeconds = 0)
        assertEquals(2100, session.targetWorkSeconds)
        assertEquals(10, session.extensionMinutesTotal)

        // Finalize produces accurate outcome and separated minute/second totals
        val summary = TimeBlockTimerEngine.finalizeSession(
            session = session,
            nowEpochMs = t0 + 1_260_000L,
            monotonicElapsedDeltaSeconds = 600
        )
        assertEquals("overran", summary.outcome)
        assertEquals(1260, summary.workSeconds)
        assertEquals(240, summary.pausedSeconds)
        assertEquals(300, summary.restSeconds)
        assertEquals(1800, summary.totalElapsedSeconds)
        assertEquals(21, summary.actualWorkMinutes)

        // Ended guard prevents mutation after ended
        val endedSession = session.copy(phase = "ended")
        assertEquals(endedSession, TimeBlockTimerEngine.extendWorkSession(endedSession, 15, t0 + 1_300_000L))
        assertEquals(endedSession, TimeBlockTimerEngine.switchToSmallerVersion(endedSession, 15, null, t0 + 1_300_000L))
        assertEquals(endedSession, TimeBlockTimerEngine.logInterruption(endedSession, "Late", true, t0 + 1_300_000L))
    }

    @Test
    fun timerRecoveryHandlesProcessDeathAndBackwardClockSkewSafely() {
        val t0 = 1_764_840_000_000L
        val running = TimeBlockTimerEngine.startSession(
            linkedBlockId = "b1",
            title = "Focus",
            targetWorkMinutes = 25,
            nowEpochMs = t0
        )
        val recoveredForward = TimeBlockTimerEngine.recoverSessionAfterRestart(running, t0 + 420_000L)
        assertNotNull(recoveredForward)
        assertTrue(recoveredForward!!.recoveredFromRestart)
        assertEquals(420, recoveredForward.accumulatedWorkSeconds)

        // Backward clock jump across restart: must never produce negative or bogus elapsed work
        val skewedSession = running.copy(phaseStartedAtEpochMs = t0 + 500_000L)
        val recoveredSkewed = TimeBlockTimerEngine.recoverSessionAfterRestart(skewedSession, nowEpochMs = t0)
        assertNotNull(recoveredSkewed)
        assertTrue(recoveredSkewed!!.recoveredFromRestart)
        assertEquals(0, recoveredSkewed.accumulatedWorkSeconds)
        assertEquals(t0, recoveredSkewed.phaseStartedAtEpochMs)

        // Ended sessions return null on recovery
        assertNull(TimeBlockTimerEngine.recoverSessionAfterRestart(running.copy(phase = "ended"), t0 + 1000L))
    }

    @Test
    fun conflictsBuffersMidnightWaveDialAndNextFreeSlotBehaveDeterministically() {
        val today = "2026-12-04"
        val prevDay = "2026-12-03"

        val fixedBlock = TimeBlockTask(
            id = "b_fixed",
            title = "Core Work",
            category = "deep-work",
            estimatedDurationMinutes = 60,
            scheduledTime = "10:00",
            plannedEndTime = "11:00",
            bufferMinutes = 15,
            date = today,
            inTimeline = true
        )
        val flexBlock = TimeBlockTask(
            id = "b_flex",
            title = "Flex Inbox",
            category = "admin",
            estimatedDurationMinutes = 30,
            scheduledTime = "",
            isFlexible = true,
            windowStart = "11:00",
            windowEnd = "14:00",
            date = today,
            inTimeline = true
        )
        val prevMidnightSpill = TimeBlockTask(
            id = "b_midnight",
            title = "Late Wind-down",
            category = "recovery",
            estimatedDurationMinutes = 90,
            scheduledTime = "23:30",
            plannedEndTime = "01:00",
            date = prevDay,
            inTimeline = true,
            isProtectedRecovery = true
        )
        val todayMidnightCross = TimeBlockTask(
            id = "b_night_cross",
            title = "Night Batch",
            category = "deep-work",
            estimatedDurationMinutes = 90,
            scheduledTime = "23:00",
            plannedEndTime = "00:30",
            date = today,
            inTimeline = true
        )

        // Direct conflict against 10:00-11:00
        val directConflict = TimeBlockLifecycleEngine.detectBlockDraftConflicts(
            tasks = listOf(fixedBlock, flexBlock, prevMidnightSpill),
            candidateDate = today,
            candidateStartTime = "10:30",
            candidateDurationMinutes = 30
        )
        assertTrue(directConflict.hasOverlap)
        assertFalse(directConflict.hasBufferCollision)

        // Buffer collision at 11:05 (fixedBlock ends 11:00 + 15m buffer -> 11:15)
        val bufferConflict = TimeBlockLifecycleEngine.detectBlockDraftConflicts(
            tasks = listOf(fixedBlock, flexBlock),
            candidateDate = today,
            candidateStartTime = "11:05",
            candidateDurationMinutes = 25
        )
        assertFalse(bufferConflict.hasOverlap)
        assertTrue(bufferConflict.hasBufferCollision)

        // Previous-day midnight spill blocks 00:15 on today
        val midnightConflict = TimeBlockLifecycleEngine.detectBlockDraftConflicts(
            tasks = listOf(prevMidnightSpill),
            candidateDate = today,
            candidateStartTime = "00:15",
            candidateDurationMinutes = 30
        )
        assertTrue(midnightConflict.hasOverlap)

        // findNextFreeTimeSlot respects fixed+buffer (11:15) while NOT letting flexBlock (isFlexible=true) block 11:15!
        val nextFree = TimeBlockLifecycleEngine.findNextFreeTimeSlot(
            tasks = listOf(fixedBlock, flexBlock),
            selectedDate = today,
            durationMinutes = 30,
            todayStr = today,
            nowMinutes = 10 * 60 + 10
        )
        assertNotNull(nextFree)
        assertEquals("11:15", nextFree!!.startTime)

        // When day is full, RescheduleTarget.NextFree falls back cleanly to flexible unscheduled pool instead of hardcoding 16:00
        val allDayBusy = TimeBlockTask(
            id = "b_full_day",
            title = "Full Retreat",
            date = today,
            scheduledTime = "06:00",
            plannedEndTime = "23:30",
            estimatedDurationMinutes = 1050,
            inTimeline = true
        )
        val candidateMove = TimeBlockTask(
            id = "b_move",
            title = "Extra Call",
            date = today,
            scheduledTime = "07:00",
            estimatedDurationMinutes = 45,
            inTimeline = true
        )
        val movedToPool = TimeBlockLifecycleEngine.rescheduleTimeBlock(
            tasks = listOf(allDayBusy, candidateMove),
            blockId = "b_move",
            target = RescheduleTarget.NextFree(dateStr = today, todayStr = today, nowMinutes = 8 * 60)
        ).first { it.id == "b_move" }
        assertFalse(movedToPool.inTimeline)
        assertEquals("", movedToPool.scheduledTime)

        // Wave & Dial projection splits midnight-crossing block and preserves continuation from prev day
        val projection = TimeBlockLifecycleEngine.buildWaveAndDialProjection(
            tasks = listOf(fixedBlock, flexBlock, prevMidnightSpill, todayMidnightCross),
            selectedDate = today,
            todayStr = today,
            nowMinutes = 10 * 60 + 15,
            settings = TimeBlockingSettings(chapterLabels = mapOf("morning" to "Sunrise Focus"))
        )
        assertEquals("Sunrise Focus", projection.timeline.timelinePeriods.first().label)
        assertTrue(projection.dialSlices.any { it.isMidnightContinuation && it.blockId == "b_midnight" })
        assertTrue(projection.dialSlices.any { it.isMidnightContinuation && it.blockId == "b_night_cross" })
        assertTrue(projection.dialSlices.any { it.isFlexible && it.blockId == "b_flex" })
    }

    @Test
    fun recoveryAdaptationPauseRetireCopyDayAndAnalyticsParityWorkCleanly() {
        val today = "2026-12-04"
        val tomorrow = "2026-12-05"
        val src = TimeBlockTask(
            id = "tb_big",
            title = "Write Chapter 4",
            category = "deep-work",
            estimatedDurationMinutes = 90,
            scheduledTime = "08:00",
            plannedEndTime = "09:30",
            date = today,
            inTimeline = true,
            minimumTitle = "Draft opening 2 paragraphs",
            minimumDurationMinutes = 15,
            isProtectedRecovery = true,
            bufferMinutes = 10
        )

        assertEquals("Protected buffer", TimeBlockLifecycleEngine.formatBufferMeaningLabel(src))
        assertEquals("Flexible buffer", TimeBlockLifecycleEngine.formatBufferMeaningLabel(src.copy(isProtectedRecovery = false, category = "admin", isFlexible = true)))
        assertEquals("Optional buffer", TimeBlockLifecycleEngine.formatBufferMeaningLabel(src.copy(isProtectedRecovery = false, category = "admin", isFlexible = false)))

        val (afterRec, adapted) = TimeBlockLifecycleEngine.createRecoveryAdaptationBlock(
            tasks = listOf(src),
            sourceBlockId = src.id,
            useMinimumVariant = true,
            nowTimeStr = "10:15",
            todayStr = today,
            nowMs = 1764843300000L
        )
        assertNotNull(adapted)
        assertEquals("Draft opening 2 paragraphs", adapted!!.title)
        assertEquals(15, adapted.estimatedDurationMinutes)
        assertEquals(src.id, adapted.adaptedFromBlockId)
        assertEquals("replaced", afterRec.first { it.id == src.id }.outcome)

        val retiredList = TimeBlockLifecycleEngine.pauseOrRetirePlanBlock(
            tasks = afterRec,
            blockId = adapted.id,
            action = "retire",
            reason = "Shifted priorities",
            nowIso = "2026-12-04T11:00:00Z"
        )
        assertEquals("retired", retiredList.first { it.id == adapted.id }.status)
        assertNotNull(retiredList.first { it.id == adapted.id }.retiredAt)

        // Copy day dedupes second invocation
        val (copiedOnce, addedOnce) = TimeBlockLifecycleEngine.copyDayPlan(listOf(src), today, tomorrow, includeCompleted = true, nowMs = 100L)
        assertEquals(1, addedOnce)
        val (_, addedTwice) = TimeBlockLifecycleEngine.copyDayPlan(copiedOnce, today, tomorrow, includeCompleted = true, nowMs = 200L)
        assertEquals(0, addedTwice)

        // Review Insights summary attributes partly_done/overran/blocked/replaced/abandoned + energy pairs
        val logs = listOf(
            UnplannedTimeLog(
                id = "l1",
                date = today,
                title = "Sprint Work",
                timePrecision = "approximate",
                timePeriod = "morning",
                durationMinutes = 35,
                outcome = "partly_done",
                interrupted = true,
                frictionTags = listOf("context_switch"),
                nextAdjustment = "Silence notifications",
                energyBefore = "steady",
                energyAfter = "low"
            ),
            UnplannedTimeLog(
                id = "l2",
                date = today,
                title = "Deep Spec",
                timePrecision = "exact",
                startTime = "13:00",
                endTime = "13:45",
                durationMinutes = 45,
                outcome = "completed",
                energyBefore = "low",
                energyAfter = "high"
            )
        )
        val insights = TimeBlockingAnalytics.computeReviewInsightsSummary(
            tasks = retiredList,
            pastLogs = logs,
            dateStr = today,
            todayStr = today,
            nowMinutes = 10 * 60 + 15
        )
        assertEquals(1, insights.exactLogsCount)
        assertEquals(1, insights.approximateLogsCount)
        assertEquals(1, insights.stateCounts["partial"])
        assertEquals(1, insights.stateCounts["completed"])
        assertEquals(1, insights.stateCounts["interrupted"])
        assertEquals(1, insights.stateCounts["retired"])
        assertEquals(1, insights.frictionPatterns.first().count)
        assertEquals(2, insights.energyPairs.size)
        assertEquals("Silence notifications", insights.nextAdjustments.first())
    }

    @Test
    fun sharedContractV25FixturesCoverAll19EdgeCasesDeterministically() {
        val root = SanctuaryJson.parseToJsonElement(resolveFixtureFile().readText()).jsonObject
        assertEquals(1, root["schemaVersion"]!!.jsonPrimitive.int)
        assertEquals(25, root["storageVersion"]!!.jsonPrimitive.int)

        val today = root["todayStr"]!!.jsonPrimitive.content
        val nowMinutes = root["nowMinutes"]!!.jsonPrimitive.int
        val nowEpochMs = root["nowEpochMs"]!!.jsonPrimitive.content.toLong()
        val states = root["states"]!!.jsonObject

        val requiredKeys = listOf(
            "empty", "current", "next", "later",
            "buffer_protected", "buffer_flexible", "buffer_optional",
            "flexible_window", "conflict",
            "timer_active", "timer_paused", "timer_rest", "timer_finished",
            "partial", "interrupted", "recovered", "missed",
            "past_exact", "past_approximate", "malformed", "offline_validation"
        )
        requiredKeys.forEach { key ->
            assertTrue("Missing fixture key: $key", states.containsKey(key))
        }

        fun decodeTasks(key: String): List<TimeBlockTask> =
            states[key]!!.jsonObject["tasks"]!!.jsonArray.map {
                SanctuaryJson.decodeFromJsonElement(TimeBlockTask.serializer(), it)
            }

        fun decodeLogs(key: String): List<UnplannedTimeLog> =
            states[key]!!.jsonObject["pastLogs"]!!.jsonArray.map {
                SanctuaryJson.decodeFromJsonElement(UnplannedTimeLog.serializer(), it)
            }

        fun decodeSession(key: String): ActiveTimeBlockTimerSession =
            SanctuaryJson.decodeFromJsonElement(
                ActiveTimeBlockTimerSession.serializer(),
                states[key]!!.jsonObject["session"]!!
            )

        // 1. Empty
        val emptyTimeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(decodeTasks("empty"), today, today, nowMinutes)
        assertNull(emptyTimeline.focalBlock)

        // 2-4. Current / Next / Later
        val combinedTimeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(
            decodeTasks("current") + decodeTasks("next") + decodeTasks("later"),
            today, today, nowMinutes
        )
        assertEquals("fx_current_1", combinedTimeline.focalBlock!!.block.id)
        assertEquals("fx_next_1", combinedTimeline.upNextAfterFocal!!.block.id)
        assertEquals("Outline 3 bullet points", TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(
            combinedTimeline.focalBlock!!.block.copy(activeScopeVariant = "minimum")
        ))

        // 5. All 3 buffer meanings
        assertEquals("protected", TimeBlockLifecycleEngine.resolveBufferMeaning(decodeTasks("buffer_protected").first()))
        assertEquals("flexible", TimeBlockLifecycleEngine.resolveBufferMeaning(decodeTasks("buffer_flexible").first()))
        assertEquals("optional", TimeBlockLifecycleEngine.resolveBufferMeaning(decodeTasks("buffer_optional").first()))

        // 6. Flexible window
        val flexProj = TimeBlockLifecycleEngine.buildWaveAndDialProjection(decodeTasks("flexible_window"), today, today, nowMinutes)
        assertTrue(flexProj.dialSlices.first().isFlexible)
        assertEquals("flexible", flexProj.timeline.timelineEntries.first().derived.displayStateKey)

        // 7. Conflict
        val conflictTasks = decodeTasks("conflict")
        val confReport = TimeBlockLifecycleEngine.detectBlockDraftConflicts(
            tasks = listOf(conflictTasks[0]),
            candidateDate = conflictTasks[1].date,
            candidateStartTime = conflictTasks[1].scheduledTime,
            candidateDurationMinutes = conflictTasks[1].estimatedDurationMinutes
        )
        assertTrue(confReport.hasOverlap)

        // 8-11. Timer active / paused / rest / finished
        val activeSnap = TimeBlockTimerEngine.computeSnapshot(decodeSession("timer_active"), nowEpochMs)
        assertEquals(600, activeSnap.workSeconds) // 300 + 300 since anchor
        val pausedSnap = TimeBlockTimerEngine.computeSnapshot(decodeSession("timer_paused"), nowEpochMs)
        assertEquals(600, pausedSnap.workSeconds)
        assertEquals(240, pausedSnap.pausedSeconds) // 120 + 120
        val restSnap = TimeBlockTimerEngine.computeSnapshot(decodeSession("timer_rest"), nowEpochMs)
        assertEquals("short_rest", restSnap.phase)
        assertEquals(180, restSnap.restSeconds)
        val finishedSum = TimeBlockTimerEngine.finalizeSession(decodeSession("timer_finished"), nowEpochMs = nowEpochMs)
        assertEquals("overran", finishedSum.outcome)

        // 12-15. Partial / Interrupted / Recovered / Missed
        val partialDerived = TimeBlockLifecycleEngine.deriveCanonicalBlockState(decodeTasks("partial").first(), today, today, nowMinutes)
        assertEquals("partial", partialDerived.displayStateKey)
        val interruptedDerived = TimeBlockLifecycleEngine.deriveCanonicalBlockState(decodeTasks("interrupted").first(), today, today, nowMinutes)
        assertEquals(CanonicalBlockState.MISSED, interruptedDerived.canonicalState)
        assertTrue(interruptedDerived.isPaused)
        val recoveredSummary = TimeBlockingAnalytics.computeReviewInsightsSummary(decodeTasks("recovered"), emptyList(), today, today, nowMinutes)
        assertEquals(1, recoveredSummary.stateCounts["recovered"])
        val missedDerived = TimeBlockLifecycleEngine.deriveCanonicalBlockState(decodeTasks("missed").first(), today, today, nowMinutes)
        assertEquals(CanonicalBlockState.MISSED, missedDerived.canonicalState)

        // 16-17. Past exact & approximate logs
        val pastSummary = TimeBlockingAnalytics.computeReviewInsightsSummary(
            emptyList(),
            decodeLogs("past_exact") + decodeLogs("past_approximate"),
            today, today, nowMinutes
        )
        assertEquals(1, pastSummary.exactLogsCount)
        assertEquals(1, pastSummary.approximateLogsCount)
        assertEquals(1, pastSummary.stateCounts["partial"])
        assertEquals(2, pastSummary.energyPairs.size)

        // 18. Malformed block quarantine & non-vanishing timeline behavior
        val malformed = decodeTasks("malformed")
        assertNull(TimeBlockLifecycleEngine.sanitizeCorruptBlockOrNull(malformed[1]))
        val sanitizedSlot = TimeBlockLifecycleEngine.sanitizeCorruptBlockOrNull(malformed[0])!!
        assertFalse(sanitizedSlot.inTimeline)
        assertEquals("", sanitizedSlot.scheduledTime)
        assertEquals(480, sanitizedSlot.estimatedDurationMinutes)
        val malTimeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(listOf(malformed[0]), today, today, nowMinutes)
        assertEquals(1, malTimeline.unscheduledBlocks.size)
        assertTrue(malTimeline.unscheduledBlocks.first().derived.timeRangeLabel.startsWith("Invalid slot"))

        // 19. Offline validation errors
        val invalidDrafts = states["offline_validation"]!!.jsonObject["invalidBlockDrafts"]!!.jsonArray
        invalidDrafts.forEach { elem ->
            val obj = elem.jsonObject
            val err = TimeBlockLifecycleEngine.validateTimeBlockDraft(
                title = obj["title"]!!.jsonPrimitive.content,
                inTimeline = true,
                scheduledTime = obj["scheduledTime"]!!.jsonPrimitive.content,
                durationMinutes = obj["durationMinutes"]!!.jsonPrimitive.int
            )
            assertNotNull(err)
        }
    }

    @Test
    fun uiAndViewModelExposeMonotonicTimerLiveDialTickerAndAccessibleTargets() {
        val vmSrc = resolveNativeSrcFile("app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt").readText()
        val waveSrc = resolveNativeSrcFile("app/src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingWaveAndDial.kt").readText()
        assertTrue(vmSrc.contains("SystemClock.elapsedRealtime()"))
        assertTrue(vmSrc.contains("lastTimerFinalizeSessionId"))
        assertTrue(waveSrc.contains("formatBufferMeaningLabel"))
        assertTrue(waveSrc.contains("while (true)"))
    }
}
