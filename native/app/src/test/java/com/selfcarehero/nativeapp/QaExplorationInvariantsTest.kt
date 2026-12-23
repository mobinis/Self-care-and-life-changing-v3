package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.QaExplorationInvariants
import com.selfcarehero.nativeapp.domain.ResearchPack
import com.selfcarehero.nativeapp.domain.ResearchPackReference
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QaExplorationInvariantsTest {

    @Test
    fun deviceMatrixMatchesRealGradleSdkAndCoversRequiredViewports() {
        assertEquals("io.github.mobinis.cairn", QaExplorationInvariants.APP_ID)
        assertEquals(26, QaExplorationInvariants.MIN_SDK)
        assertEquals(36, QaExplorationInvariants.TARGET_SDK)
        assertTrue(QaExplorationInvariants.CI_API_LEVELS.contains(QaExplorationInvariants.MIN_SDK))
        assertEquals(4, QaExplorationInvariants.REQUIRED_VIEWPORT_PROFILES.size)
        val widths = QaExplorationInvariants.REQUIRED_VIEWPORT_PROFILES.map { it.widthDp }
        assertTrue(widths.containsAll(listOf(360, 390, 412, 840)))
    }

    @Test
    fun destructiveActionSafetyGuardProtectsUserRecords() {
        assertFalse(QaExplorationInvariants.isDestructiveActionAllowed("Delete", "Morning Journal"))
        assertFalse(QaExplorationInvariants.isDestructiveActionAllowed("Factory Reset", "App Data"))
        assertTrue(QaExplorationInvariants.isDestructiveActionAllowed("Delete", "QA_FX_Temp Note"))
        assertTrue(QaExplorationInvariants.isDestructiveActionAllowed("Delete", "Temp", targetIsQaOwned = true))
        assertTrue(QaExplorationInvariants.isDestructiveActionAllowed("Open Details", "Morning Journal"))
    }

    @Test
    fun cleanAppStatePassesAllInvariants() {
        val state = AppState(
            coins = 25,
            pinLockEnabled = false,
            dailyXpSoftCap = 100,
            dailyXpHardCap = 200,
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "tb_1",
                    title = "QA_FX_Focus",
                    scheduledTime = "09:00",
                    plannedEndTime = "09:45",
                    estimatedDurationMinutes = 45,
                    actualDurationMinutes = 0
                )
            )
        )
        assertTrue(QaExplorationInvariants.checkAppStateInvariants(state).isEmpty())
    }

    @Test
    fun detectsDuplicateIdsBadTimeRangesDanglingPackRefAndUnsafePinLock() {
        val state = AppState(
            coins = -5,
            pinLockEnabled = true,
            pinHash = "",
            dailyXpSoftCap = 300,
            dailyXpHardCap = 150,
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "dup",
                    scheduledTime = "10:00",
                    plannedEndTime = "10:00",
                    estimatedDurationMinutes = 0,
                    actualDurationMinutes = -1
                ),
                TimeBlockTask(
                    id = "dup",
                    scheduledTime = "25:99",
                    estimatedDurationMinutes = 30,
                    actualDurationMinutes = 0
                )
            ),
            curatedLibrary = CuratedLibraryState(
                resources = listOf(
                    CuratedResourceRecord(id = "res_1", title = "One"),
                    CuratedResourceRecord(id = "res_1", title = "Dup")
                ),
                researchPacks = listOf(
                    ResearchPack(
                        id = "pack_1",
                        title = "Pack",
                        references = listOf(ResearchPackReference(resourceId = "missing_res"))
                    )
                )
            )
        )
        val codes = QaExplorationInvariants.checkAppStateInvariants(state).map { it.code }.toSet()
        assertTrue("duplicate_id" in codes)
        assertTrue("invalid_duration" in codes)
        assertTrue("invalid_actual_duration" in codes)
        assertTrue("invalid_time_format" in codes)
        assertTrue("zero_length_time_range" in codes)
        assertTrue("dangling_resource_ref" in codes)
        assertTrue("pin_enabled_without_hash" in codes)
        assertTrue("negative_coins" in codes)
        assertTrue("inverted_xp_caps" in codes)
    }
}
