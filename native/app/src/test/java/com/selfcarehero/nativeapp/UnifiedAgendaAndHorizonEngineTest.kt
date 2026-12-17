package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.DayPeriodKey
import com.selfcarehero.nativeapp.domain.HorizonRowKind
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.UnifiedAgendaAndHorizonEngine
import com.selfcarehero.nativeapp.domain.UnifiedNextStepActionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UnifiedAgendaAndHorizonEngineTest {

    private fun resolveNativeAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return when {
            File(cwd, "src/main/java").exists() -> cwd
            File(cwd, "app/src/main/java").exists() -> File(cwd, "app")
            File(cwd, "native/app/src/main/java").exists() -> File(cwd, "native/app")
            else -> cwd
        }
    }

    @Test
    fun unifiedAgendaNowRecommendsShortGentleBlockInLowEnergyMode() {
        val today = "2026-12-17"
        val tasks = listOf(
            TimeBlockTask(
                id = "tb_deep",
                title = "Deep Architecture Sprint",
                category = "deep-work",
                estimatedDurationMinutes = 90,
                scheduledTime = "10:00",
                plannedEndTime = "11:30",
                date = today,
                inTimeline = true
            ),
            TimeBlockTask(
                id = "tb_walk",
                title = "Take a short walk",
                category = "recovery",
                estimatedDurationMinutes = 15,
                scheduledTime = "10:30",
                plannedEndTime = "10:45",
                date = today,
                inTimeline = true
            )
        )

        val timeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(
            tasks = tasks,
            selectedDate = today,
            todayStr = today,
            nowMinutes = 9 * 60 + 30,
            lowEnergyMode = true
        )

        val state = UnifiedAgendaAndHorizonEngine.buildUnifiedAgendaState(
            timeline = timeline,
            activeTimer = null,
            nowMinutes = 9 * 60 + 30,
            nowEpochMs = 1_700_000_000_000L
        )

        assertTrue(state.lowEnergyMode)
        assertEquals("Take a short walk", state.nextBestStep.title)
        assertEquals(UnifiedNextStepActionKind.START_BLOCK, state.nextBestStep.actionKind)
        assertTrue(state.nextBestStep.reasonLine.contains("fits your energy", ignoreCase = true))
        assertEquals(1, state.sections.size)
        assertEquals(DayPeriodKey.MORNING, state.sections.first().period)
    }

    @Test
    fun unifiedAgendaNowShowsInProgressBannerAndGroupsMorningAfternoonEvening() {
        val today = "2026-12-17"
        val tasks = listOf(
            TimeBlockTask(
                id = "tb_m",
                title = "Hydrate",
                category = "health",
                estimatedDurationMinutes = 10,
                scheduledTime = "08:00",
                plannedEndTime = "08:10",
                date = today,
                completed = true,
                inTimeline = true
            ),
            TimeBlockTask(
                id = "tb_a",
                title = "Work session",
                category = "deep-work",
                estimatedDurationMinutes = 50,
                scheduledTime = "13:00",
                plannedEndTime = "13:50",
                date = today,
                inTimeline = true
            ),
            TimeBlockTask(
                id = "tb_e",
                title = "Read",
                category = "learning",
                estimatedDurationMinutes = 30,
                scheduledTime = "18:30",
                plannedEndTime = "19:00",
                date = today,
                inTimeline = true
            )
        )

        val timer = ActiveTimeBlockTimerSession(
            sessionId = "sess_1",
            linkedBlockId = "tb_a",
            title = "Work session",
            phase = "work",
            targetWorkSeconds = 50 * 60,
            accumulatedWorkSeconds = 600,
            phaseStartedAtEpochMs = 1_700_000_000_000L,
            startedAtEpochMs = 1_700_000_000_000L
        )

        val timeline = TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(
            tasks = tasks,
            selectedDate = today,
            todayStr = today,
            nowMinutes = 13 * 60 + 10,
            lowEnergyMode = false
        )

        val state = UnifiedAgendaAndHorizonEngine.buildUnifiedAgendaState(
            timeline = timeline,
            activeTimer = timer,
            nowMinutes = 13 * 60 + 10,
            nowEpochMs = 1_700_000_000_000L
        )

        assertNotNull(state.inProgress)
        assertEquals("Work session", state.inProgress?.title)
        assertEquals(3, state.sections.size)
        assertEquals(DayPeriodKey.MORNING, state.sections[0].period)
        assertEquals(DayPeriodKey.AFTERNOON, state.sections[1].period)
        assertEquals(DayPeriodKey.EVENING, state.sections[2].period)
        assertEquals(1, state.completedCount)
        assertEquals(3, state.totalScheduledCount)
    }

    @Test
    fun horizonPlanInterleavesFocusBreaksOpenTimeAndFlexibleTasks() {
        val today = "2026-12-17"
        val tasks = listOf(
            TimeBlockTask(
                id = "tb_focus_1",
                title = "Focus block",
                category = "deep-work",
                estimatedDurationMinutes = 90,
                scheduledTime = "07:00",
                plannedEndTime = "08:30",
                date = today,
                inTimeline = true
            ),
            TimeBlockTask(
                id = "tb_break_1",
                title = "Break",
                category = "recovery",
                estimatedDurationMinutes = 15,
                scheduledTime = "08:30",
                plannedEndTime = "08:45",
                date = today,
                inTimeline = true
            ),
            TimeBlockTask(
                id = "tb_focus_2",
                title = "Deep study",
                category = "learning",
                estimatedDurationMinutes = 60,
                scheduledTime = "10:00",
                plannedEndTime = "11:00",
                date = today,
                inTimeline = true
            ),
            TimeBlockTask(
                id = "tb_flex_1",
                title = "Inbox zero",
                category = "admin",
                estimatedDurationMinutes = 25,
                scheduledTime = "",
                date = today,
                inTimeline = false,
                isFlexible = true
            )
        )

        val horizon = UnifiedAgendaAndHorizonEngine.buildHorizonPlanState(
            allTasks = tasks,
            selectedDate = today,
            todayStr = today,
            nowMinutes = 7 * 60 + 15,
            settings = TimeBlockingSettings(startHour = 7, endHour = 16),
            circadianConfig = CircadianConfig()
        )

        assertTrue(horizon.isToday)
        assertEquals(9, horizon.curvePoints.size)
        assertTrue(horizon.curvePoints.all { it.energyLevel in 0.16f..0.96f })
        assertTrue(horizon.rows.any { it.kind == HorizonRowKind.FOCUS_BLOCK && it.isNow })
        assertTrue(horizon.rows.any { it.kind == HorizonRowKind.BREAK_BUFFER })
        assertTrue(horizon.rows.any { it.kind == HorizonRowKind.OPEN_TIME && it.durationMinutes == 75 })
        assertEquals(1, horizon.flexibleTasks.size)
        assertNotNull(horizon.nextRecommendedOpenSlot)
    }

    @Test
    fun unifiedAgendaAndHorizonScreenRespectsInkEmberTokenDiscipline() {
        val file = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingUnifiedAndHorizon.kt")
        assertTrue(file.exists())
        val src = file.readText()
        assertFalse(src.contains("Color.White"))
        assertFalse(src.contains("Color.Black"))
        assertFalse(src.contains("Color(0x"))
        assertFalse(src.contains("FontWeight.Black"))
    }
}
