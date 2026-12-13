package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SystemActionLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class LifeSystemsParityTest {

    private val zone = ZoneId.of("UTC")
    private val fixedClock = Clock.fixed(Instant.parse("2026-05-15T10:00:00Z"), zone)

    @Test
    fun `draft validation catches blank or oversized system names and required actions`() {
        val invalid = LifeSystemEngine.validateLifeSystemDraft(
            name = "   ",
            minTitle = "",
            stdTitle = "   "
        )
        assertFalse(invalid.valid)
        assertNotNull(invalid.nameError)
        assertNotNull(invalid.minError)
        assertNotNull(invalid.stdError)

        val valid = LifeSystemEngine.validateLifeSystemDraft(
            name = "Deep Reading",
            minTitle = "Read 2 paragraphs",
            stdTitle = "Read 20 minutes"
        )
        assertTrue(valid.valid)
        assertNull(valid.nameError)
        assertNull(valid.minError)
        assertNull(valid.stdError)
    }

    @Test
    fun `daily check-in computes remaining recovery and low-energy counts accurately`() {
        val seed = SeedDataFactory.createInitialState(fixedClock)
        val today = "2026-05-15"

        val before = LifeSystemEngine.computeDailySystemsCheckIn(seed.systems.orEmpty(), seed, todayStr = today)
        assertEquals(2, before.totalActiveToday)
        assertEquals(0, before.keptAliveToday)
        assertFalse(before.allKeptAlive)

        val afterOne = seed.copy(
            ev = listOf(
                EventRecord(t = fixedClock.millis(), d = today, n = "l2", c = 2, x = 15),
                EventRecord(t = fixedClock.millis(), d = today, n = "m1", c = 1, x = 15)
            )
        )
        val doneCheck = LifeSystemEngine.computeDailySystemsCheckIn(afterOne.systems.orEmpty(), afterOne, todayStr = today)
        assertEquals(2, doneCheck.keptAliveToday)
        assertEquals(0, doneCheck.remainingCount)
        assertTrue(doneCheck.allKeptAlive)
    }

    @Test
    fun `weekly review helper updates timestamps nextReviewDate and respects cadence`() {
        val sys = LifeSystem(
            id = "sys_focus",
            name = "Deep Work",
            reviewCadence = "weekly",
            minimum = SystemActionLevel("minimum", "Open notes and write 3 bullets"),
            standard = SystemActionLevel("standard", "Focus 45 minutes")
        )
        assertTrue(LifeSystemEngine.isReviewDue(sys, todayStr = "2026-05-15", nowMs = fixedClock.millis()))

        val reviewed = LifeSystemEngine.applySystemReviewUpdate(
            system = sys,
            updatedMinTitle = "Write 1 sentence",
            updatedTrigger = "Morning coffee",
            nextPrompt = "Did phone stay in another room?",
            todayStr = "2026-05-15",
            nowMs = fixedClock.millis()
        )
        assertEquals("Write 1 sentence", reviewed.minimum.title)
        assertEquals("Morning coffee", reviewed.trigger)
        assertEquals("Did phone stay in another room?", reviewed.weeklyReviewPrompt)
        assertEquals("2026-05-22", reviewed.nextReviewDate)
        assertFalse(LifeSystemEngine.isReviewDue(reviewed, todayStr = "2026-05-16", nowMs = fixedClock.millis()))
        assertTrue(LifeSystemEngine.isReviewDue(reviewed, todayStr = "2026-05-22", nowMs = fixedClock.millis()))
    }

    @Test
    fun `weekday formatter summarizes daily weekdays weekends and custom schedules`() {
        assertEquals("Daily", LifeSystemEngine.formatActiveWeekdaysSummary(null))
        assertEquals("Daily", LifeSystemEngine.formatActiveWeekdaysSummary(listOf(0, 1, 2, 3, 4, 5, 6)))
        assertEquals("Weekdays", LifeSystemEngine.formatActiveWeekdaysSummary(listOf(1, 2, 3, 4, 5)))
        assertEquals("Weekends", LifeSystemEngine.formatActiveWeekdaysSummary(listOf(0, 6)))
        assertEquals("Mon, Wed, Fri", LifeSystemEngine.formatActiveWeekdaysSummary(listOf(5, 1, 3)))
    }

    @Test
    fun `time block builder links system safely with zero implicit alarm mutation`() {
        val sys = LifeSystem(
            id = "sys_read",
            name = "Night Reading",
            area = "Learning",
            icon = "📖",
            preferredTime = "evening",
            minimum = SystemActionLevel("minimum", "2 pages"),
            standard = SystemActionLevel("standard", "20 minutes")
        )
        val input = LifeSystemEngine.buildSuggestedTimeBlockInput(
            system = sys,
            targetDateStr = "2026-05-15",
            durationMinutes = 30
        )
        assertEquals("sys_read", input.linkedSystemId)
        assertEquals("study", input.category)
        assertEquals(QuickPlacement.SPECIFIC_TIME, input.placement)
        assertEquals("19:30", input.startTime)
        assertEquals(30, input.durationMinutes)
        assertFalse(input.reminderEnabled)
        assertFalse(input.hardAlarmEnabled)
    }

    @Test
    fun `life system engine stays pure kotlin and ui preserves Ink and Ember contracts`() {
        val root = findProjectRoot()
        val engineText = File(root, "app/src/main/java/com/selfcarehero/nativeapp/domain/LifeSystemEngine.kt").readText()
        assertFalse(engineText.contains("import android."))
        assertFalse(engineText.contains("import androidx."))

        val uiText = File(root, "app/src/main/java/com/selfcarehero/nativeapp/ui/screens/LifeSystemsSection.kt").readText()
        assertFalse(uiText.contains("Color.White"))
        assertFalse(uiText.contains("Color(0x"))
        assertFalse(uiText.contains("FontWeight.Black"))
        assertFalse(uiText.contains("\"BloomQuest\""))
        assertFalse(uiText.contains("\"Sanctuary\""))
    }

    private fun findProjectRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(6) {
            if (File(dir, "app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()) return dir
            val nativeSub = File(dir, "native")
            if (File(nativeSub, "app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()) return nativeSub
            dir = dir.parentFile ?: return dir
        }
        return File(".").absoluteFile
    }
}
