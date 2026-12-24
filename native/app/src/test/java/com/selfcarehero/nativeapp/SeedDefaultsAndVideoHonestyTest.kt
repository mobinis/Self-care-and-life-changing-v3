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
    fun initialVideoCatalogueUsesSevenApprovedYouTubeLinksWithoutPlaceholders() {
        val expectedUrls = mapOf(
            "vid_breathing" to "https://www.youtube.com/watch?v=u8v7twudi7M",
            "vid_listening" to "https://www.youtube.com/watch?v=R1vskiVDwl4",
            "vid_boundaries" to "https://www.youtube.com/watch?v=4SCrXqbhmCY",
            "vid_conflict" to "https://www.youtube.com/watch?v=nrfjYwY5SSE",
            "vid_confidence" to "https://www.youtube.com/watch?v=HAnw168huqA",
            "vid_friends" to "https://www.youtube.com/watch?v=I9hJ_Rux9y0",
            "vid_eq_emotions" to "https://www.youtube.com/watch?v=t8UhRBwmvd4"
        )
        val videos = SeedDataFactory.initialVideos()
        assertTrue("Expected exactly 7 seeded videos", videos.size == 7)
        videos.forEach { v ->
            assertFalse("Video '${v.title}' must not point to sample cartoon bucket", v.url.contains("gtv-videos-bucket/sample"))
            assertFalse("Video '${v.title}' must not point to BigBuckBunny", v.url.contains("BigBuckBunny"))
            assertTrue("Video '${v.id}' URL mismatch: ${v.url}", v.url == expectedUrls[v.id])
            assertFalse("Video '${v.title}' description must not contain Placeholder prefix", v.description.contains("Placeholder"))
            assertFalse("Video '${v.title}' tags must not contain Placeholder", "Placeholder" in v.tags)
        }

        val sample = videos.first()
        val (badUpdated, badResult) = com.selfcarehero.nativeapp.domain.LibraryResourceEngine.updateVideoResource(
            existing = sample,
            title = "Updated Title",
            instructor = "Test Channel",
            url = "javascript:alert(1)",
            category = "Breathwork"
        )
        assertFalse("Unsafe URL must fail validation", badResult.ok)
        assertTrue("Unsafe URL must not return updated item", badUpdated == null)

        val (goodUpdated, goodResult) = com.selfcarehero.nativeapp.domain.LibraryResourceEngine.updateVideoResource(
            existing = sample,
            title = "Box Breathing Reset",
            instructor = "Verified Channel",
            url = "https://www.youtube.com/watch?v=u8v7twudi7M",
            category = "Breathwork",
            durationLabel = "4 min"
        )
        assertTrue("Valid HTTPS YouTube URL must pass validation", goodResult.ok)
        assertTrue("Updated video must persist title, channel, and duration", goodUpdated != null && goodUpdated.instructor == "Verified Channel" && goodUpdated.durationLabel == "4 min")
    }

    @Test
    fun android12SamsungOneUiGuideIncludesAlarmsSpecialAccess() {
        val guide = com.selfcarehero.nativeapp.domain.AlarmPermissionPolicy.resolveOemBatteryGuide("samsung", "samsung")
        assertTrue("Samsung guide must flag aggressive background killing", guide.hasAggressiveKiller)
        assertTrue("Samsung guide must reference Alarms & reminders special access for Android 12+", guide.steps.any { it.contains("Alarms & reminders") })
        assertTrue("Samsung guide must reference Unrestricted battery option", guide.steps.any { it.contains("Unrestricted") })
    }
}
