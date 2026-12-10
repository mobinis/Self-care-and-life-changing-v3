package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.ActivityRecord
import com.selfcarehero.nativeapp.domain.AdvancedReminder
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.FrictionLogEntry
import com.selfcarehero.nativeapp.domain.GoalMilestone
import com.selfcarehero.nativeapp.domain.ImpactDeedRecord
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.QuickAddGoalParams
import com.selfcarehero.nativeapp.domain.QuickAddTaskParams
import com.selfcarehero.nativeapp.domain.ReadingSessionRecord
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.UrgeItem
import com.selfcarehero.nativeapp.domain.WeeklyReviewEntry
import com.selfcarehero.nativeapp.domain.WorkoutSessionRecord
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

    @Test
    fun deepAnalyticsHelpersAndPlaceholderCountMatchZeroFloorAndWebSpecs() {
        val emptyGauges = AnalyticsAndReviewEngine.computeRadialGaugeMetrics(AppState(), days = 7, clock = fixedClock)
        assertEquals(0, emptyGauges.energyBalancePercent)
        assertEquals(0, emptyGauges.focusGoalPercent)
        assertEquals(0, emptyGauges.deepWorkPercent)

        val placeholderState = AppState(
            nodes = listOf(
                NodeItem(id = "learn", p = "0", n = "Sample Pillar Ignored"),
                NodeItem(id = "h1", p = "learn", n = "Sample habit item"),
                NodeItem(id = "h2", p = "learn", n = "Morning reading")
            ),
            timeBlocks = listOf(
                TimeBlockTask(id = "tb1", title = "Test Focus Block", date = "2026-05-15"),
                TimeBlockTask(id = "tb2", title = "Deep Ship Sprint", date = "2026-05-15")
            ),
            connectedTimeBlocks = listOf(
                ConnectedTimeBlock(id = "ctb1", title = "Dummy sync", date = "2026-05-15", startTime = "09:00", endTime = "10:00", durationMinutes = 60, estimatedDurationMinutes = 60, actualDurationMinutes = 60, category = "deep-work", outcome = "completed", isCompleted = true),
                ConnectedTimeBlock(id = "ctb2", title = "Recovery walk", date = "2026-05-14", startTime = "16:00", endTime = "16:30", durationMinutes = 30, estimatedDurationMinutes = 30, actualDurationMinutes = 30, category = "recovery", outcome = "completed", isCompleted = true)
            ),
            advancedReminders = listOf(
                AdvancedReminder(id = "ar1", title = "Placeholder reminder", scheduledTime = fixedClock.millis())
            ),
            multiDayAlarms = listOf(
                MultiDayAlarm(id = "ma1", label = "Todo recurring check"),
                MultiDayAlarm(id = "ma2", label = "Morning Bell")
            ),
            connectedTasks = listOf(
                ConnectedTask(id = "tk1", title = "Design Review", priority = "high", status = "done", completedAt = fixedClock.millis(), tags = listOf("energy:high")),
                ConnectedTask(id = "tk2", title = "Inbox sweep", priority = "low", status = "todo")
            ),
            ev = listOf(
                EventRecord(t = fixedClock.millis(), d = "2026-05-15", n = "h2", c = 1, x = 15)
            ),
            jr = listOf(
                JournalEntry(id = "j1", d = "2026-05-15", m = 5, t = "Focused")
            ),
            measurableTargets = listOf(
                MeasurableTarget(id = "mt1", title = "Read Pages", targetValue = 100.0, currentProgress = 50.0, targetDate = "2026-06-15", status = "active")
            ),
            activityRecords = listOf(
                ActivityRecord(id = "act1", date = "2026-05-14", targetId = "mt1", value = 35.0, domain = "reading", durationMinutes = 40)
            ),
            workoutSessions = listOf(
                WorkoutSessionRecord(id = "ws1", date = "2026-05-15", routineName = "Push Day", durationMinutes = 35, totalVolumeReps = 80)
            ),
            readingSessions = listOf(
                ReadingSessionRecord(id = "rs1", date = "2026-05-15", bookTitle = "Meditations", pagesRead = 20, durationMinutes = 25)
            ),
            impactDeeds = listOf(
                ImpactDeedRecord(id = "id1", title = "Helped a friend", date = "2026-05-15")
            )
        )

        // 1 node + 1 timeBlock + 1 connectedTimeBlock + 1 advancedReminder + 1 multiDayAlarm = 5
        assertEquals(5, AnalyticsAndReviewEngine.countPlaceholderItems(placeholderState))

        val slices = AnalyticsAndReviewEngine.computeCategoryAllocation(placeholderState.connectedTimeBlocks.orEmpty(), days = 30, clock = fixedClock)
        assertEquals(2, slices.size)
        assertEquals("deep-work", slices.first().category)
        assertEquals(67, slices.first().percentage)

        val energy = AnalyticsAndReviewEngine.computeEnergyAllocation(placeholderState.connectedTasks.orEmpty(), placeholderState.connectedTimeBlocks.orEmpty())
        assertEquals(4, energy.size)
        assertTrue(energy.first { it.tier == "high" }.count >= 1)
        assertTrue(energy.first { it.tier == "recovery" }.count >= 1)

        val trend = AnalyticsAndReviewEngine.computeHabitMoodTrendSeries(placeholderState, days = 7, clock = fixedClock)
        assertEquals(7, trend.size)
        assertEquals(5, trend.last().moodRating)
        assertEquals(1, trend.last().habitsCompleted)

        val comparative = AnalyticsAndReviewEngine.computeComparativeMetrics(placeholderState, clock = fixedClock)
        assertEquals(90, comparative.period7d.focusMinutes)
        assertEquals(1, comparative.period7d.tasksCompleted)

        val projections = AnalyticsAndReviewEngine.computeTargetProjections(placeholderState, clock = fixedClock)
        assertEquals(1, projections.size)
        assertEquals(50, projections.first().percent)
        assertTrue(projections.first().dailyVelocity >= 5.0)
        assertTrue(projections.first().isOnTrack)

        val heatmap = AnalyticsAndReviewEngine.computeUnifiedHeatmap98Days(placeholderState, domain = "all", clock = fixedClock)
        assertEquals(98, heatmap.size)
        assertEquals(4, heatmap.last().count)
        assertEquals(3, heatmap.last().intensity)
        assertEquals(20, heatmap.last().details.readingPages)
    }

    private fun epoch(isoDateTime: String): Long {
        return Instant.parse("${isoDateTime}Z").toEpochMilli()
    }
}
