package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CompetenceRhythmEngine
import com.selfcarehero.nativeapp.domain.CompetenceStage
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalHubMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompetenceRhythmEngineTest {

    @Test
    fun classifyStageCoversAllSevenCompetenceLevels() {
        assertEquals(
            CompetenceStage.EXPOSED,
            CompetenceRhythmEngine.classifyStage(lessonsDone = 0, totalLessons = 2, exercisePassed = false, actionsLogged = 0)
        )
        assertEquals(
            CompetenceStage.RECOGNIZES,
            CompetenceRhythmEngine.classifyStage(lessonsDone = 0, totalLessons = 2, exercisePassed = false, actionsLogged = 1)
        )
        assertEquals(
            CompetenceStage.EXPLAINS,
            CompetenceRhythmEngine.classifyStage(lessonsDone = 1, totalLessons = 2, exercisePassed = false, actionsLogged = 0)
        )
        assertEquals(
            CompetenceStage.PRACTICED,
            CompetenceRhythmEngine.classifyStage(lessonsDone = 0, totalLessons = 2, exercisePassed = true, actionsLogged = 0)
        )
        assertEquals(
            CompetenceStage.APPLIED,
            CompetenceRhythmEngine.classifyStage(lessonsDone = 1, totalLessons = 2, exercisePassed = true, actionsLogged = 1)
        )
        assertEquals(
            CompetenceStage.CONSISTENT,
            CompetenceRhythmEngine.classifyStage(lessonsDone = 2, totalLessons = 2, exercisePassed = true, actionsLogged = 3)
        )
        assertEquals(
            CompetenceStage.TEACHABLE,
            CompetenceRhythmEngine.classifyStage(lessonsDone = 2, totalLessons = 2, exercisePassed = true, actionsLogged = 5)
        )
    }

    @Test
    fun weeklyRhythmFramesZeroActivityAsGuiltFreeRecovery() {
        val state = AppState(ev = emptyList(), jr = emptyList(), timeBlocks = emptyList())
        val rhythm = CompetenceRhythmEngine.computeWeeklyRhythm(state, "2026-12-22")
        assertEquals(0, rhythm.activeDaysCount)
        assertEquals(7, rhythm.restDaysCount)
        assertEquals("Rest & Recovery Week", rhythm.rhythmLabel)
        val lowered = rhythm.guiltFreeMessage.lowercase()
        assertFalse(lowered.contains("fail"))
        assertFalse(lowered.contains("miss"))
        assertFalse(lowered.contains("lazy"))
    }

    @Test
    fun competenceSummaryIncludesSixteenDomainsPlusMoneyPillar() {
        val state = AppState()
        val summary = CompetenceRhythmEngine.computeCompetenceSummary(state)
        assertTrue(summary.items.size >= 17)
        val total = summary.countsByStage.values.sum()
        assertEquals(summary.items.size, total)
    }

    @Test
    fun weeklyRhythmExcludesSoftDeletedJournalEntriesWhenMetadataProvided() {
        val activeEntry = JournalEntry(id = "j_active", d = "2026-12-22", m = 4, t = "Steady day")
        val deletedEntry = JournalEntry(id = "j_deleted", d = "2026-12-21", m = 2, t = "Removed note")
        val state = AppState(
            ev = emptyList(),
            jr = listOf(activeEntry, deletedEntry),
            timeBlocks = emptyList()
        )
        val metadata = mapOf(
            "j_active" to JournalHubMetadata(entryId = "j_active", deletedAtMs = null),
            "j_deleted" to JournalHubMetadata(entryId = "j_deleted", deletedAtMs = 1_700_000_000_000L)
        )
        val rhythm = CompetenceRhythmEngine.computeWeeklyRhythm(state, "2026-12-22", metadata)
        val dayActive = rhythm.days.first { it.date == "2026-12-22" }
        val dayDeleted = rhythm.days.first { it.date == "2026-12-21" }
        assertEquals(1, dayActive.journalCount)
        assertTrue(dayActive.isActive)
        assertEquals(0, dayDeleted.journalCount)
        assertFalse(dayDeleted.isActive)
        assertEquals(1, rhythm.activeDaysCount)
    }
}
