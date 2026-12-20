package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Phase 3 regression tests covering:
 * - N-006: DeviceSelfTestRunner uses typed loadSnapshotResult() in AD16 and real-scheduling probes.
 * - N-007: TimeBlockLifecycleEngine.combineAdjacentBlocks refuses cross-date merges and preserves same-date merging.
 *
 * NOTE: Verified statically in container; NOT executed locally (no JDK/Android SDK in container).
 * Run in JDK 17 / Android SDK 36 environment:
 *   cd native && ./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.Phase3AuditRegressionTest" --no-daemon
 */
class Phase3AuditRegressionTest {

    @Test
    fun n006_deviceSelfTestProbesUseTypedLoadSnapshotResult() {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        val appDir = candidates.firstOrNull { File(it, "src/main/AndroidManifest.xml").exists() }
            ?: error("Unable to locate native/app directory")
        val runnerFile = File(appDir, "src/main/java/com/selfcarehero/nativeapp/alarms/DeviceSelfTestRunner.kt")
        assertTrue("Missing DeviceSelfTestRunner.kt", runnerFile.exists())
        val source = runnerFile.readText()

        assertTrue(
            "AD16 must handle typed DirectBootLoadResult from loadSnapshotResult()",
            source.contains("deSurvived = when (val snapRes = directBootStore.loadSnapshotResult())")
        )
        assertTrue(
            "Real scheduling probe must handle typed DirectBootLoadResult from loadSnapshotResult()",
            source.contains("directBootPresent = when (val snapRes = directBootStore.loadSnapshotResult())")
        )
        assertTrue(
            "Real scheduling cleanup check must never treat Corrupt/Unreadable as deleted",
            source.contains("val dbGone = when (val snapRes = directBootStore.loadSnapshotResult())")
        )
        assertFalse(
            "AD16 must not fall back to lossy directBootStore.loadSnapshot().instances",
            source.contains("deSurvived = directBootStore.loadSnapshot().instances")
        )
        assertFalse(
            "Real scheduling probe must not fall back to lossy directBootStore.loadSnapshot().instances",
            source.contains("directBootPresent = directBootStore.loadSnapshot().instances")
        )
        assertFalse(
            "Real scheduling cleanup must not fall back to lossy directBootStore.loadSnapshot().instances",
            source.contains("val dbGone = directBootStore.loadSnapshot().instances")
        )
    }

    @Test
    fun n007_combineAdjacentBlocksRefusesCrossDateMergeAndMergesSameDate() {
        val monMorning = TimeBlockTask(
            id = "tb_mon",
            title = "Focus Block A",
            date = "2026-12-21",
            scheduledTime = "09:00",
            plannedEndTime = "09:30",
            estimatedDurationMinutes = 30,
            actualDurationMinutes = 30,
            inTimeline = true
        )
        val monNext = TimeBlockTask(
            id = "tb_mon_2",
            title = "Focus Block B",
            date = "2026-12-21",
            scheduledTime = "09:30",
            plannedEndTime = "10:15",
            estimatedDurationMinutes = 45,
            actualDurationMinutes = 45,
            inTimeline = true
        )
        val tueMorning = TimeBlockTask(
            id = "tb_tue",
            title = "Tuesday Block",
            date = "2026-12-22",
            scheduledTime = "09:30",
            plannedEndTime = "10:00",
            estimatedDurationMinutes = 30,
            actualDurationMinutes = 30,
            inTimeline = true
        )

        val crossDateResult = TimeBlockLifecycleEngine.combineAdjacentBlocks(
            tasks = listOf(monMorning, tueMorning),
            firstBlockId = "tb_mon",
            secondBlockId = "tb_tue"
        )
        assertEquals(2, crossDateResult.size)
        assertEquals(listOf("tb_mon", "tb_tue"), crossDateResult.map { it.id })

        val sameDateResult = TimeBlockLifecycleEngine.combineAdjacentBlocks(
            tasks = listOf(monMorning, monNext, tueMorning),
            firstBlockId = "tb_mon",
            secondBlockId = "tb_mon_2"
        )
        assertEquals(2, sameDateResult.size)
        val merged = sameDateResult.first { it.id == "tb_mon" }
        assertEquals("Focus Block A + Focus Block B", merged.title)
        assertEquals(75, merged.estimatedDurationMinutes)
        assertEquals("10:15", merged.plannedEndTime)
        assertTrue(sameDateResult.any { it.id == "tb_tue" })
    }
}
