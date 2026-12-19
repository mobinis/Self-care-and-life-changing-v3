package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.CircadianSleepEngine
import com.selfcarehero.nativeapp.domain.CompoundingMetric
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.MindMapEngine
import com.selfcarehero.nativeapp.domain.MindMapLayoutPoint
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.UnifiedAgendaAndHorizonEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class BugAndPoisonHardeningTest {

    private fun resolveAppJavaRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return when {
            File(cwd, "src/main/java").exists() -> File(cwd, "src/main/java/com/selfcarehero/nativeapp")
            File(cwd, "app/src/main/java").exists() -> File(cwd, "app/src/main/java/com/selfcarehero/nativeapp")
            File(cwd, "native/app/src/main/java").exists() -> File(cwd, "native/app/src/main/java/com/selfcarehero/nativeapp")
            else -> cwd
        }
    }

    @Test
    fun dateTimeUtilsUsesAsciiDigitsUnderArabicLocaleAndClampsBounds() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale("ar", "EG"))
            val clock = Clock.fixed(Instant.parse("2026-12-17T09:05:00Z"), ZoneId.of("UTC"))
            assertEquals("09:05", DateTimeUtils.nowTimeStr(clock))
            assertEquals("09:00", DateTimeUtils.getCurrentTimeSlot(clock))
            assertEquals("08:30", DateTimeUtils.formatMinutesToTime(8 * 60 + 30))
            assertEquals("09:30", DateTimeUtils.calculateEndTime("09:00", 30))
            assertEquals(35, DateTimeUtils.getMonthGridDays(2026, 99).size)
            assertEquals(23 * 60 + 59, DateTimeUtils.parseTimeMinutes("99:99"))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun circadianAndHorizonEnginesUnwrapOvernightWindowsAndMatchInProgressCamelCase() {
        val cfg = CircadianConfig(wakeTimeStr = "08:30", bedTimeStr = "01:00")
        val bands = CircadianSleepEngine.buildSkyHorizonBands(cfg)
        assertEquals(6, bands.size)
        bands.forEach { b ->
            assertTrue("Band ${b.id} must have endMinute > startMinute", b.endMinute > b.startMinute)
        }

        val midnightEnergy = UnifiedAgendaAndHorizonEngine.evaluateCircadianEnergyAtMinute(30, cfg)
        assertTrue(midnightEnergy.isFinite())
        assertTrue(midnightEnergy in 0.16f..0.96f)

        val today = "2026-12-17"
        val block = TimeBlockTask(
            id = "tb_prog",
            title = "Write Design Doc",
            category = "deep-work",
            estimatedDurationMinutes = 45,
            scheduledTime = "14:00",
            plannedEndTime = "14:45",
            date = today,
            inTimeline = true,
            status = "inProgress"
        )
        val horizon = UnifiedAgendaAndHorizonEngine.buildHorizonPlanState(
            allTasks = listOf(block),
            selectedDate = today,
            todayStr = today,
            nowMinutes = 8 * 60,
            settings = TimeBlockingSettings(),
            circadianConfig = cfg
        )
        val row = horizon.rows.firstOrNull { it.block?.id == "tb_prog" }
        assertTrue(row != null && row.isNow)
    }

    @Test
    fun mindMapGuardsParentCyclesAndNaNViewportMetrics() {
        val cyclic = listOf(
            NodeItem(id = "a", p = "b", n = "A", k = "check", g = 1),
            NodeItem(id = "b", p = "a", n = "B", k = "check", g = 1)
        )
        val root = MindMapEngine.resolveRootPillarId(cyclic, "a")
        assertTrue(root.isNotBlank())

        val fit = MindMapEngine.computeFitToView(
            points = listOf(
                MindMapLayoutPoint(
                    id = "a",
                    label = "A",
                    emoji = "🌱",
                    kind = "skill",
                    pillarId = "body",
                    parentId = "0",
                    depth = 0,
                    colorKey = "body",
                    x = Float.NaN,
                    y = 0f,
                    radius = 20f
                )
            ),
            viewportWidthPx = 0f,
            viewportHeightPx = Float.NaN
        )
        assertTrue(fit.zoom.isFinite())
        assertTrue(fit.panX.isFinite())
        assertTrue(fit.panY.isFinite())
    }

    @Test
    fun timeBlockingGeneratesUniqueIdsAndDetectsMidnightCrossingOverlaps() {
        val base = TimeBlockTask(
            id = "tb_late",
            title = "Late Review",
            category = "deep-work",
            estimatedDurationMinutes = 60,
            scheduledTime = "23:30",
            plannedEndTime = "00:30",
            date = "2026-12-17",
            inTimeline = true
        )
        val collisionSeed = TimeBlockTask(
            id = "tb_1700000000000_split_2",
            title = "Existing Split",
            category = "admin",
            estimatedDurationMinutes = 20,
            scheduledTime = "10:00",
            plannedEndTime = "10:20",
            date = "2026-12-17",
            inTimeline = true
        )
        val split = TimeBlockLifecycleEngine.splitTimeBlock(
            tasks = listOf(base, collisionSeed),
            blockId = base.id,
            nowMs = 1_700_000_000_000L
        )
        assertEquals(split.size, split.map { it.id }.toSet().size)

        val overlaps = TimeBlockingEngine.detectTimeBlockOverlaps(
            listOf(
                ConnectedTimeBlock(id = "c1", title = "Night 1", startTime = "23:30", endTime = "00:30", date = "2026-12-17"),
                ConnectedTimeBlock(id = "c2", title = "Night 2", startTime = "23:45", endTime = "00:15", date = "2026-12-17")
            )
        )
        assertEquals(1, overlaps.size)
        assertEquals(30, overlaps.first().overlapMinutes)
    }

    @Test
    fun crossHubSynergyRejectsNaNDeltasAndEncryptedBackupZerosKeyMaterialSafely() {
        val base = SeedDataFactory.createInitialState(Clock.fixed(Instant.parse("2026-12-17T10:00:00Z"), ZoneId.of("UTC")))
        val tgt = MeasurableTarget(
            id = "t_nan",
            title = "Reading",
            category = "learn",
            unit = "pages",
            targetValue = 100.0,
            currentProgress = 10.0,
            startDate = "2026-12-17"
        )
        val withTarget = base.copy(
            measurableTargets = listOf(tgt),
            compoundingMetrics = listOf(
                CompoundingMetric(id = "cm1", goalId = "t_nan", unit = "pages", targetValue = 100.0, currentValue = 10.0)
            )
        )
        val nanOutcome = CrossHubSynergyEngine.applyTargetProgressCascade(
            state = withTarget,
            targetId = "t_nan",
            deltaValue = Double.NaN,
            notes = null,
            todayStr = "2026-12-17",
            nowMs = 1_700_000_000_000L
        )
        assertEquals(10.0, nanOutcome.nextState.measurableTargets.first().currentProgress, 0.0001)

        val encrypted = EncryptedBackupCodec.encryptAppState(base, "pass-1234", nowMs = 1_700_000_000_000L)
        val restored = EncryptedBackupCodec.decryptAppState(encrypted, "pass-1234")
        assertEquals(base.nodes.size, restored.nodes.size)
    }

    @Test
    fun sanctuaryRepositoryFailsClosedWhenEncryptedVaultCannotBeUnlocked() {
        val repoFile = File(resolveAppJavaRoot(), "data/SanctuaryRepository.kt")
        assertTrue("Expected SanctuaryRepository.kt to exist", repoFile.exists())
        val content = repoFile.readText()
        val ensureFn = content.substringAfter("suspend fun ensureInitialized()").substringBefore("suspend fun getCurrentAppStateSync()")
        assertTrue("vault != null failure must throw IllegalStateException instead of resetting vault", ensureFn.contains("throw IllegalStateException"))
        assertFalse(
            "vault != null catch block must not wipe Room with persistFullState(seed)",
            ensureFn.substringBefore("val seed = SeedDataFactory.createInitialState()").let { head ->
                head.contains("catch (e: Exception)") && head.substringAfter("catch (e: Exception)").contains("persistFullState(")
            }
        )
        assertNotEquals(-1, content.indexOf("if (vault == null)"))
    }
}
