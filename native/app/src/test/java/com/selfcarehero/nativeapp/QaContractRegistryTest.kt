package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.PersistedSelfTestState
import com.selfcarehero.nativeapp.domain.QaContractRegistry
import com.selfcarehero.nativeapp.domain.QaFindingClass
import com.selfcarehero.nativeapp.domain.QaLayerCounts
import com.selfcarehero.nativeapp.domain.QaVerificationLayer
import com.selfcarehero.nativeapp.domain.SelfTestEngine
import com.selfcarehero.nativeapp.domain.SelfTestStatus
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QaContractRegistryTest {

    @Test
    fun contractRegistryCoversEverySanctuaryRouteAndGrowthHubWithRequiredSpecs() {
        val routeIds = SanctuaryRoute.entries.map { it.route }
        val hubIds = GrowthHub.entries.map { it.id }

        val report = QaContractRegistry.validateCompleteness(routeIds, hubIds)
        assertEquals("Expected 14 SanctuaryRoutes", 14, report.expectedRoutes)
        assertEquals("Expected 14 GrowthHubs", 14, report.expectedHubs)
        assertTrue(
            "Contract registry gaps found: missingRoutes=${report.missingRoutes}, extraRoutes=${report.extraRoutes}, missingHubs=${report.missingHubs}, extraHubs=${report.extraHubs}, invalid=${report.invalidContracts}",
            report.isComplete
        )
    }

    @Test
    fun layerCountsNeverReportCleanWhenZeroExecutedOrBlockedOrInconclusive() {
        assertEquals("NOT_EXECUTED", QaContractRegistry.classifyRunVerdict(QaLayerCounts()))
        assertFalse(QaLayerCounts().isClean)

        val blocked = QaLayerCounts(passed = 10, blocked = 1)
        assertEquals("INCOMPLETE_BLOCKED", QaContractRegistry.classifyRunVerdict(blocked))
        assertFalse(blocked.isClean)

        val notRun = QaLayerCounts(passed = 10, notRun = 2)
        assertEquals("INCOMPLETE_BLOCKED", QaContractRegistry.classifyRunVerdict(notRun))
        assertFalse(notRun.isClean)

        val inconclusive = QaLayerCounts(passed = 5, inconclusive = 1)
        assertEquals("INCONCLUSIVE", QaContractRegistry.classifyRunVerdict(inconclusive))
        assertFalse(inconclusive.isClean)

        val failed = QaLayerCounts(passed = 5, failed = 1)
        assertEquals("FAIL", QaContractRegistry.classifyRunVerdict(failed))
        assertFalse(failed.isClean)

        val clean = QaLayerCounts(passed = 16, skipped = 0)
        assertEquals("PASS", QaContractRegistry.classifyRunVerdict(clean))
        assertTrue(clean.isClean)
    }

    @Test
    fun sixVerificationLayersAndFourFindingClassesAreDistinct() {
        assertEquals(6, QaVerificationLayer.entries.size)
        assertEquals(6, QaVerificationLayer.entries.map { it.id }.toSet().size)
        assertEquals(4, QaFindingClass.entries.size)
        assertEquals(4, QaFindingClass.entries.map { it.id }.toSet().size)
    }

    @Test
    fun selfTestSummaryAndFindingsClassifyDefectsAndBlockedChecksHonestly() {
        val auto = SelfTestEngine.defaultAutoCatalog().mapIndexed { idx, item ->
            when (idx) {
                0 -> item.copy(status = SelfTestStatus.FAIL, reason = "DB check failed")
                1 -> item.copy(status = SelfTestStatus.COULD_NOT_RUN, reason = "Permission blocked")
                2 -> item.copy(status = SelfTestStatus.NEEDS_ATTENTION, reason = "Volume low")
                else -> item.copy(status = SelfTestStatus.PASS, reason = "ok")
            }
        }
        val state = PersistedSelfTestState(autoResults = auto)
        val summary = SelfTestEngine.computeSummary(state)
        assertEquals(1, summary.failed)
        assertTrue(summary.blocked >= 1)
        assertTrue(summary.inconclusive >= 1)
        assertEquals(14, summary.routeContractsCount)
        assertEquals(14, summary.hubContractsCount)

        val findings = SelfTestEngine.collectOpenFindings(state)
        val byId = findings.associateBy { it.id }
        assertEquals(QaFindingClass.APP_DEFECT, byId[auto[0].id]?.findingClass)
        assertEquals(QaFindingClass.INFRA_FAILURE, byId[auto[1].id]?.findingClass)
        assertEquals(QaFindingClass.INCONCLUSIVE, byId[auto[2].id]?.findingClass)
    }
}
