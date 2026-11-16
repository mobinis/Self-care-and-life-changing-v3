package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.OfflineCopilotEngine
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.UrgeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarGridAndShutdownSyncTest {

    @Test
    fun googleCalendarGridAssignsSeparateColumnsToOverlappingBlocksAndFullWidthToIsolatedOnes() {
        val tasks = listOf(
            TimeBlockTask(id = "t1", title = "Deep Work", date = "2026-05-15", scheduledTime = "09:00", plannedEndTime = "11:00", estimatedDurationMinutes = 120, inTimeline = true),
            TimeBlockTask(id = "t2", title = "Call", date = "2026-05-15", scheduledTime = "09:30", plannedEndTime = "10:15", estimatedDurationMinutes = 45, inTimeline = true),
            TimeBlockTask(id = "t3", title = "Notes", date = "2026-05-15", scheduledTime = "10:30", plannedEndTime = "11:00", estimatedDurationMinutes = 30, inTimeline = true),
            TimeBlockTask(id = "t4", title = "Lunch", date = "2026-05-15", scheduledTime = "12:00", plannedEndTime = "12:45", estimatedDurationMinutes = 45, inTimeline = true)
        )

        val laidOut = TimeBlockingEngine.computeGoogleCalendarGridBlocks(tasks, selectedDate = "2026-05-15", startHour = 6)
        assertEquals(4, laidOut.size)

        val t1 = laidOut.first { it.task.id == "t1" }
        val t2 = laidOut.first { it.task.id == "t2" }
        val t3 = laidOut.first { it.task.id == "t3" }
        val t4 = laidOut.first { it.task.id == "t4" }

        assertEquals(2, t1.totalColumns)
        assertEquals(0, t1.columnIndex)
        assertEquals(1, t2.columnIndex)
        // t3 starts at 10:30 after t2 ends at 10:15 -> reuses column 1 without spawning a 3rd column
        assertEquals(1, t3.columnIndex)
        assertEquals(2, t3.totalColumns)

        // Isolated block gets full width
        assertEquals(1, t4.totalColumns)
        assertEquals(1f, t4.widthFraction, 0.001f)
    }

    @Test
    fun dailyShutdownRolloverMovesUnfinishedBlocksAndSyncsDayNoteToJournalIdempotently() {
        val tasks = listOf(
            TimeBlockTask(id = "done1", title = "Morning Study", date = "2026-05-15", scheduledTime = "07:00", estimatedDurationMinutes = 45, completed = true, inTimeline = true),
            TimeBlockTask(id = "todo1", title = "Write Docs", date = "2026-05-15", scheduledTime = "15:00", estimatedDurationMinutes = 60, completed = false, inTimeline = true)
        )
        val rollover = TimeBlockingEngine.prepareDailyShutdownRollover(
            tasks = tasks,
            dateStr = "2026-05-15",
            rolloverToTomorrow = true,
            tomorrowStr = "2026-05-16"
        )
        assertEquals(1, rollover.completedCount)
        assertEquals(1, rollover.rolledOverCount)
        assertEquals(50, rollover.focusScorePercent)

        val moved = rollover.updatedTasks.first { it.id == "todo1" }
        assertEquals("2026-05-16", moved.date)
        assertFalse(moved.inTimeline)
        assertEquals("postponed", moved.outcome)

        var state = AppState(v = 24)
        state = TimeBlockingEngine.syncDayNoteToJournal(state, "2026-05-15", "Solid focus morning", moodRating = 3, nowMs = 100L)
        state = TimeBlockingEngine.syncDayNoteToJournal(state, "2026-05-15", "Solid focus morning + walk", moodRating = 4, nowMs = 200L)
        assertEquals(1, state.jr.size)
        assertEquals("Solid focus morning + walk", state.jr.first().t)
        assertEquals(4, state.jr.first().m)

        // Clearing note removes synced session journal entry
        state = TimeBlockingEngine.syncDayNoteToJournal(state, "2026-05-15", "   ", nowMs = 300L)
        assertTrue(state.jr.isEmpty())
    }

    @Test
    fun offlineCopilotRecommendsUrgeSurfingOrMvdAndAnswersPromptsWithoutNetwork() {
        val seed = SeedDataFactory.createInitialState()
        val withUrge = seed.copy(
            urges = listOf(UrgeItem(id = "u1", d = seed.lastVisitDate, trigger = "fatigue", preIntensity = 9, postIntensity = 5, outcomeStatus = "SURFED"))
        )
        val urgeBrief = OfflineCopilotEngine.analyzeStateForBriefing(withUrge, todayStr = seed.lastVisitDate)
        assertEquals("urge_surf", urgeBrief.suggestedActionType)

        val streakReply = OfflineCopilotEngine.answerOfflinePrompt("What is my XP level and streak?", seed)
        assertTrue(streakReply.contains("Level"))
        assertTrue(streakReply.contains("XP"))
    }
}
