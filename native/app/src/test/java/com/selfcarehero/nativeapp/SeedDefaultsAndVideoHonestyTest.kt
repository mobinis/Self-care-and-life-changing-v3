package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.SeedDataFactory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDefaultsAndVideoHonestyTest {

    @Test
    fun firstLaunchNodesAndAlertsAreNeutralWithoutForcedFaithOrMedication() {
        val nodes = SeedDataFactory.initialNodes()
        val nodeIds = nodes.map { it.id }.toSet()
        assertFalse("First-launch nodes must not force faith pillar", "faith" in nodeIds)
        assertFalse("First-launch nodes must not force prayer item", "f1" in nodeIds)
        assertFalse("First-launch nodes must not force scripture item", "f2" in nodeIds)
        assertTrue("Neutral core pillars should remain", setOf("learn", "build", "body", "mind", "care").all { it in nodeIds })

        val alerts = SeedDataFactory.initialAlerts()
        val alertIds = alerts.map { it.id }.toSet()
        assertFalse("First-launch alerts must not force medication reminder", "r_meds" in alertIds)
        assertFalse("First-launch alerts must not force prayer alert", "r_prayer" in alertIds)
    }

    @Test
    fun optionalTemplatesExistAndDoNotCollideWithDefaultSeedIds() {
        val defaultNodeIds = SeedDataFactory.initialNodes().map { it.id }.toSet()
        val defaultAlertIds = SeedDataFactory.initialAlerts().map { it.id }.toSet()

        val faithNodes = SeedDataFactory.optionalFaithNodes()
        assertTrue(faithNodes.any { it.id == "faith" })
        assertTrue(faithNodes.none { it.id in defaultNodeIds })

        val faithAlerts = SeedDataFactory.optionalFaithAlerts()
        assertTrue(faithAlerts.any { it.id == "r_prayer" })
        assertTrue(faithAlerts.none { it.id in defaultAlertIds })

        val medAlerts = SeedDataFactory.optionalMedicationAlerts()
        assertTrue(medAlerts.any { it.id == "r_meds" })
        assertTrue(medAlerts.none { it.id in defaultAlertIds })
    }

    @Test
    fun initialVideoCatalogueContainsNoGenericCartoonSampleMp4Urls() {
        val videos = SeedDataFactory.initialVideos()
        assertTrue("Placeholder video metadata should remain present", videos.isNotEmpty())
        videos.forEach { v ->
            assertFalse("Video '${v.title}' must not point to sample cartoon bucket", v.url.contains("gtv-videos-bucket/sample"))
            assertFalse("Video '${v.title}' must not point to BigBuckBunny", v.url.contains("BigBuckBunny"))
            assertTrue("Video '${v.title}' URL should be blank placeholder", v.url.isBlank())
            assertTrue("Video '${v.title}' description must honestly note placeholder status", v.description.contains("Placeholder"))
        }
    }
}
