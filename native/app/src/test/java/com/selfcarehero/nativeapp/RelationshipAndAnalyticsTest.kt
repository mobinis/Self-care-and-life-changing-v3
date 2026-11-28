package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.FrictionLogEntry
import com.selfcarehero.nativeapp.domain.GoalMilestone
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.QuickAddGoalParams
import com.selfcarehero.nativeapp.domain.QuickAddTaskParams
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.UrgeItem
import com.selfcarehero.nativeapp.domain.WeeklyReviewEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class RelationshipAndAnalyticsTest {
    private val utcZone = ZoneId.of("UTC")
    private val fixedClock = Clock.fixed(Instant.parse("2026-05-15T12:00:00Z"), utcZone)

    @Test
    fun canonicalDomainsAndNonDestructiveDetachWorkAsSpecified() {
        val domains = RelationshipEngine.createInitialTransformationDomains(1000L)
        assertEquals(14, domains.size)
        assertTrue(domains.any { it.key == "fitness_movement" })

        val task = ConnectedTask(id = "t1", title = "Read", goalId = "g1", timeBlockId = null, isBacklog = false)
        val detachedTask = RelationshipEngine.detachTaskFromGoal(task, 2000L)
        assertNull(detachedTask.goalId)
        assertTrue(detachedTask.isBacklog)

        val goal = ConnectedGoal(
            id = "g1",
            domainId = "d1",
            title = "Ship Native App",
            milestones = listOf(
                GoalMilestone("m1", "Chunk 1", isCompleted = true),
                GoalMilestone("m2", "Chunk 2", isCompleted = false)
            )
        )
        val detachedGoal = RelationshipEngine.detachGoalFromDomain(goal, 2000L)
        assertNull(detachedGoal.domainId)

        val progress = RelationshipEngine.calculateGoalProgress(
            goal,
            listOf(ConnectedTask(id = "t1", status = "done"), ConnectedTask(id = "t2", status = "todo"))
        )
        assertEquals(50, progress)
    }

    @Test
    fun quickAddAndAdaptersAndCrossEntityCompletionAreLossless() {
        assertFalse(RelationshipEngine.validateTaskPayload(QuickAddTaskParams(title = "")).valid)
        val (task, block) = RelationshipEngine.createQuickAddTask(
            QuickAddTaskParams(
                title = "Deep Focus",
                estimatedDurationMinutes = 45,
                scheduleTimeBlock = true,
                startTime = "09:00",
                energyLevel = "high"
            ),
            nowMs = 5000L,
            clock = fixedClock
        )
        assertNotNull(block)
        assertEquals("09:45", block!!.endTime)
        assertTrue(task.tags.contains("energy:high"))

        val tb = TimeBlockTask(id = "x1", title = "Sprint", category = "deep-work", date = "2026-05-15", scheduledTime = "10:00", estimatedDurationMinutes = 30, actualDurationMinutes = 30, inTimeline = true)
        val roundTrip = RelationshipEngine.connectedTimeBlockToTimeBlockTask(RelationshipEngine.timeBlockTaskToConnectedTimeBlock(tb))
        assertEquals("Sprint", roundTrip.title)
        assertEquals("10:30", roundTrip.plannedEndTime)

        val goal = RelationshipEngine.createQuickAddGoal(QuickAddGoalParams(title = "Run 5k", initialMilestones = listOf("Week 1", "Week 2")), nowMs = 100L)
        assertEquals(2, goal.milestones.size)

        val (updated, xp, coins) = RelationshipEngine.handleCrossEntityCompletion(
            AppState(v = 24, connectedTimeBlocks = listOf(block)),
            "task",
            block.id,
            "2026-05-15",
            6000L
        )
        assertEquals(20, xp)
        assertEquals(5, coins)
        assertTrue(updated.connectedTimeBlocks!!.first().isCompleted == true)
    }

    @Test
    fun analyticsFrictionAndReviewEngineProduceAccurateMetrics() {
        val state = AppState(
            v = 24,
            nodes = listOf(
                NodeItem(id = "learn", p = "0", n = "Learn"),
                NodeItem(id = "build", p = "0", n = "Build"),
                NodeItem(id = "body", p = "0", n = "Body"),
                NodeItem(id = "w", p = "body", e = "💧", n = "Drink water")
            ),
            ev = listOf(
                EventRecord(t = fixedClock.millis(), d = "2026-05-15", n = "w", c = 1, x = 15),
                EventRecord(t = fixedClock.millis(), d = "2026-05-14", n = "w", c = 1, x = 15)
            ),
            jr = listOf(
                JournalEntry(id = "j1", d = "2026-05-15", m = 4, t = "Great"),
                JournalEntry(id = "j2", d = "2026-05-14", m = 4, t = "Good"),
                JournalEntry(id = "j3", d = "2026-05-13", m = 2, t = "Tired")
            ),
            urges = listOf(
                UrgeItem(id = "u1", d = "2026-05-15", trigger = "boredom", preIntensity = 8, postIntensity = 3, outcomeStatus = "SURFED", somaticSensations = listOf("restless"))
            ),
            connectedTimeBlocks = listOf(
                ConnectedTimeBlock(id = "cb1", date = "2026-05-15", startTime = "09:00", endTime = "10:00", durationMinutes = 60, estimatedDurationMinutes = 60, actualDurationMinutes = 45, category = "deep-work", outcome = "completed")
            )
        )

        val analytics = AnalyticsAndReviewEngine.computeAnalytics(state)
        assertEquals(1, analytics.correlations.size)
        assertEquals(4.0, analytics.correlations.first().avgMoodDone, 0.01)
        assertEquals(100, analytics.urgeAnalytics.successRate)
        assertEquals(5.0, analytics.urgeAnalytics.avgIntensityDrop, 0.01)

        val radar = AnalyticsAndReviewEngine.computeMultiAxisPillarRadar(state, days = 30, clock = fixedClock)
        assertEquals(5, radar.dimensions.size)

        val emptyRadar = AnalyticsAndReviewEngine.computeMultiAxisPillarRadar(AppState(), days = 30, clock = fixedClock)
        assertEquals(5, emptyRadar.dimensions.size)
        assertTrue(emptyRadar.dimensions.all { it.score == 0 })
        assertEquals(0, emptyRadar.overallSymmetryScore)
        assertEquals("Unstarted", emptyRadar.dominantAxis)

        val friction = AnalyticsAndReviewEngine.analyzeFrictionPatterns(
            listOf(
                FrictionLogEntry(id = "f1", taskId = "t1", reason = "low_energy", actionTaken = "snooze", timestamp = epoch("2026-05-15T14:30:00")),
                FrictionLogEntry(id = "f2", taskId = "t2", reason = "low_energy", actionTaken = "miss", timestamp = epoch("2026-05-15T15:00:00"))
            ),
            zoneId = utcZone
        )
        assertEquals("low_energy", friction.topReason?.reason)
        assertEquals("afternoon", friction.peakWindow)
        assertTrue(friction.recommendation.contains("Low energy"))

        val reviewSummary = AnalyticsAndReviewEngine.aggregateReviewPeriodData(state, "weekly", clock = fixedClock, zoneId = utcZone)
        assertEquals(60, reviewSummary.focusMinutesPlanned)
        assertEquals(45, reviewSummary.focusMinutesCompleted)
        assertEquals("1h 15m", AnalyticsAndReviewEngine.formatMinutesToHoursMinutes(75))

        val due = AnalyticsAndReviewEngine.isReviewDue(state.copy(weeklyReviews = listOf(WeeklyReviewEntry(id = "wr1", weekEndDate = "2026-05-05", completedAt = 100L))), "weekly", fixedClock, utcZone)
        assertTrue(due.isDue)

        val recap = AnalyticsAndReviewEngine.computeRollingStreakRecap(state, daysCount = 7, clock = fixedClock, zoneId = utcZone)
        assertEquals(7, recap.days.size)
        assertTrue(recap.activeDaysCount >= 3)
    }

    private fun epoch(isoDateTime: String): Long {
        return Instant.parse("${isoDateTime}Z").toEpochMilli()
    }
}
