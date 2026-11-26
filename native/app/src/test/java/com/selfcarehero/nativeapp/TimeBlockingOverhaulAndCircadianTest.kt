package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.CircadianPhase
import com.selfcarehero.nativeapp.domain.CircadianSleepEngine
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.MissedBlockAction
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.TimeBlockingState
import com.selfcarehero.nativeapp.domain.UnplannedTimeLog
import com.selfcarehero.nativeapp.domain.VideoResourceItem
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeBlockingOverhaulAndCircadianTest {

    @Test
    fun circadianWindowsAndPhasesEvaluateAccurately() {
        val cfg = CircadianConfig(
            wakeTimeStr = "07:00",
            bedTimeStr = "23:00",
            caffeineCutoffHoursBeforeSleep = 10,
            screenCurfewHoursBeforeSleep = 2,
            enabled = true
        )
        val windows = CircadianSleepEngine.computeCircadianWindows(
            wakeTime = cfg.wakeTimeStr,
            bedTime = cfg.bedTimeStr,
            caffeineCutoffHoursBeforeSleep = cfg.caffeineCutoffHoursBeforeSleep,
            screenCurfewHoursBeforeSleep = cfg.screenCurfewHoursBeforeSleep
        )
        // 07:00 + 45m = 07:45 (465m), 23:00 - 570m = 13:30 (810m), 23:00 - 75m = 21:45 (1305m)
        assertEquals(465, windows.cortisolPeakStart)
        assertEquals(810, windows.caffeineCutoffMins)
        assertEquals(1305, windows.melatoninStartMins)

        assertEquals(CircadianPhase.PEAK_CORTISOL, CircadianSleepEngine.evaluateCircadianStatus(9 * 60, cfg).phase)
        assertEquals(CircadianPhase.THERMAL_DIP, CircadianSleepEngine.evaluateCircadianStatus(14 * 60, cfg).phase)
        val adenosine = CircadianSleepEngine.evaluateCircadianStatus(18 * 60, cfg)
        assertEquals(CircadianPhase.CAFFEINE_CUTOFF, adenosine.phase)
        assertEquals("Adenosine Clearance Window", adenosine.label)
        assertEquals(CircadianPhase.MELATONIN_GATE, CircadianSleepEngine.evaluateCircadianStatus(22 * 60, cfg).phase)
        assertEquals(CircadianPhase.SLEEP_REST, CircadianSleepEngine.evaluateCircadianStatus(2 * 60, cfg).phase)
    }

    @Test
    fun dayOverviewDeduplicatesUnplannedOverlapAgainstCompletedPlannedBlocks() {
        val tbState = TimeBlockingState(
            tasks = listOf(
                TimeBlockTask(
                    id = "tb1",
                    title = "Deep Coding",
                    category = "deep-work",
                    estimatedDurationMinutes = 60,
                    actualDurationMinutes = 60,
                    scheduledTime = "09:00",
                    date = "2026-11-26",
                    completed = true,
                    inTimeline = true
                )
            ),
            categories = TimeBlockingEngine.DEFAULT_CATEGORY_REGISTRY,
            unplannedTimeLogs = listOf(
                // 09:30-10:30 overlaps 30m with completed 09:00-10:00 block, so only 30m extra unplanned counts
                UnplannedTimeLog(
                    id = "up1",
                    date = "2026-11-26",
                    startTime = "09:30",
                    endTime = "10:30",
                    durationMinutes = 60,
                    title = "Urgent call",
                    category = "admin"
                )
            )
        )
        val overview = TimeBlockingAnalytics.computeDayTimeSpentOverview(tbState, "2026-11-26")
        assertEquals(60, overview.plannedMinutes)
        assertEquals(60, overview.actualPlannedMinutes)
        assertEquals(60, overview.unplannedMinutesRaw)
        assertEquals(30, overview.unplannedMinutesDeduplicated)
        assertEquals(90, overview.totalMinutesSpent)
    }

    @Test
    fun allocationSegmentsSumExactlyToFull24Hours() {
        val tbState = TimeBlockingState(
            tasks = listOf(
                TimeBlockTask(
                    id = "tb_a",
                    title = "Writing",
                    category = "deep-work",
                    estimatedDurationMinutes = 90,
                    actualDurationMinutes = 90,
                    scheduledTime = "09:00",
                    date = "2026-11-26",
                    completed = true,
                    inTimeline = true
                )
            ),
            categories = TimeBlockingEngine.DEFAULT_CATEGORY_REGISTRY
        )
        val segments = TimeBlockingAnalytics.buildDayAllocationSegments(tbState, "2026-11-26", "07:00", "23:00")
        assertEquals(1440, segments.sumOf { it.minutes })
        assertTrue(segments.any { it.id == "tb_a" && it.minutes == 90 })
    }

    @Test
    fun missedBlockTriageUpdatesOnlyTargetBlockNonCascading() {
        val tasks = listOf(
            TimeBlockTask(
                id = "late_1",
                title = "Missed Study",
                category = "deep-work",
                estimatedDurationMinutes = 60,
                scheduledTime = "09:00",
                date = "2026-11-26",
                inTimeline = true
            ),
            TimeBlockTask(
                id = "untouched_2",
                title = "Afternoon Walk",
                category = "fitness",
                estimatedDurationMinutes = 30,
                scheduledTime = "15:00",
                date = "2026-11-26",
                inTimeline = true
            )
        )

        val recovered = TimeBlockingAnalytics.applyMissedBlockDecision(
            tasks = tasks,
            blockId = "late_1",
            action = MissedBlockAction.RECOVER,
            currentMinutes = 11 * 60 + 5,
            todayStr = "2026-11-26"
        )
        val lateRecovered = recovered.first { it.id == "late_1" }
        val other = recovered.first { it.id == "untouched_2" }
        assertEquals(15, lateRecovered.estimatedDurationMinutes)
        assertEquals("11:15", lateRecovered.scheduledTime)
        assertEquals("15:00", other.scheduledTime)

        val movedTomorrow = TimeBlockingAnalytics.applyMissedBlockDecision(
            tasks = tasks,
            blockId = "late_1",
            action = MissedBlockAction.TOMORROW,
            currentMinutes = 11 * 60 + 5,
            todayStr = "2026-11-26"
        )
        assertEquals("2026-11-27", movedTomorrow.first { it.id == "late_1" }.date)
    }

    @Test
    fun crossAppIdeasAndCognitiveLoadAndBackwardCompatibleSerializationWork() {
        val state = AppState(
            roadmapGoals = listOf(RoadmapGoal(id = "g1", title = "Publish Cairn", estimatedDurationMinutes = 60)),
            bookResources = listOf(BookResourceItem(id = "b1", title = "Deep Work", status = "reading")),
            videoResources = listOf(VideoResourceItem(id = "v1", title = "Kotlin Compose Layout")),
            jr = listOf(JournalEntry(id = "j1", d = "2026-11-26", m = 3, t = "Focus on one stone at a time")),
            systems = listOf(LifeSystem(id = "s1", name = "Evening Walk", area = "Body")),
            timeBlockingSettings = TimeBlockingSettings(startHour = 7, endHour = 22, slotInterval = 30, trackingPreference = "timer"),
            timeBlockingAutoBufferEnabled = false
        )
        val ideas = TimeBlockingAnalytics.collectCrossAppBlockIdeas(state)
        assertEquals(4, ideas.size)

        val load = TimeBlockingAnalytics.evaluateCognitiveLoad(
            tasks = listOf(
                TimeBlockTask(id = "1", title = "Focus A", category = "deep-work", estimatedDurationMinutes = 180, date = "2026-11-26", inTimeline = true),
                TimeBlockTask(id = "2", title = "Focus B", category = "deep-work", estimatedDurationMinutes = 120, date = "2026-11-26", inTimeline = true)
            ),
            dateStr = "2026-11-26"
        )
        assertTrue(load.ericssonCeilingExceeded)
        assertTrue(load.lowBufferWarning)

        val legacyJson = """{"v":23,"nodes":[],"ev":[],"jr":[],"rm":[]}"""
        val decodedLegacy = SanctuaryJson.decodeFromString(AppState.serializer(), legacyJson)
        val migrated = BackupEngine.migrateToLatest(decodedLegacy)
        assertNotNull(migrated)

        val encoded = SanctuaryJson.encodeToString(state)
        val roundTrip = SanctuaryJson.decodeFromString(AppState.serializer(), encoded)
        assertEquals("Body", LifeSystemEngine.normalizeLifeSystem(roundTrip.systems!!.first()).area)
        assertEquals("timer", roundTrip.timeBlockingSettings?.trackingPreference)
        assertFalse(roundTrip.timeBlockingAutoBufferEnabled ?: true)
    }
}
