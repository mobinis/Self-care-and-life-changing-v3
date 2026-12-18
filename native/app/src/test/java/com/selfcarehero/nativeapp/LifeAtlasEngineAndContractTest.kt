package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.LifeAtlasCatalog
import com.selfcarehero.nativeapp.domain.LifeAtlasDueState
import com.selfcarehero.nativeapp.domain.LifeAtlasEngine
import com.selfcarehero.nativeapp.domain.LifeAtlasViewFilter
import com.selfcarehero.nativeapp.domain.LifeCadence
import com.selfcarehero.nativeapp.domain.LifeDirection
import com.selfcarehero.nativeapp.domain.LifePriority
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.domain.LifeTrackerType
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LifeAtlasEngineAndContractTest {

    private val today = "2026-12-17"
    private val nowMs = 1_797_500_000_000L

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
    }

    @Test
    fun catalogProvides120UniqueBlueprintsAcrossAll12RealmsAndValidStarterPacks() {
        val blueprints = LifeAtlasCatalog.blueprints
        assertEquals(120, blueprints.size)
        assertEquals(blueprints.size, blueprints.map { it.id }.toSet().size)
        assertEquals(blueprints.size, blueprints.map { it.title.lowercase() }.toSet().size)

        LifeRealm.entries.forEach { realm ->
            val count = blueprints.count { it.realm == realm }
            assertEquals("Expected 10 blueprints in realm ${realm.label}", 10, count)
        }

        assertEquals(5, LifeAtlasCatalog.starterPacks.size)
        LifeAtlasCatalog.starterPacks.forEach { pack ->
            assertTrue("Starter pack ${pack.id} should not be empty", pack.blueprintIds.isNotEmpty())
            pack.blueprintIds.forEach { bpId ->
                assertNotNull("Starter pack ${pack.id} references unknown blueprint $bpId", LifeAtlasCatalog.blueprintById(bpId))
            }
        }
    }

    @Test
    fun blueprintAndStarterPackInstallationDeduplicatesCleanly() {
        val pack = LifeAtlasCatalog.starterPacks.first()
        val firstBatch = LifeAtlasEngine.installStarterPack(pack, emptyList(), today, nowMs)
        assertEquals(pack.blueprintIds.size, firstBatch.size)

        val secondBatch = LifeAtlasEngine.installStarterPack(pack, firstBatch, today, nowMs + 1000L)
        assertTrue("Re-installing same starter pack must not create duplicates", secondBatch.isEmpty())

        val bp = LifeAtlasCatalog.blueprintById(pack.blueprintIds.first())!!
        assertNull(LifeAtlasEngine.instantiateBlueprint(bp, firstBatch, today, nowMs + 2000L))
    }

    @Test
    fun supportsAllSevenTrackerMechanicsStreaksTrendsAndDueCalculations() {
        // 1. COUNTER (Daily hydration)
        val counter = LifeAtlasEngine.createItem(
            id = "c1", title = "Hydration", realm = LifeRealm.BODY_VITALS,
            trackerType = LifeTrackerType.COUNTER, cadence = LifeCadence.DAILY,
            unit = "glasses", step = 1.0, targetValue = 8.0, todayStr = today, nowMs = nowMs
        )
        // 2. METRIC (Weight, lower is better)
        val metric = LifeAtlasEngine.createItem(
            id = "m1", title = "Body Weight", realm = LifeRealm.BODY_VITALS,
            trackerType = LifeTrackerType.METRIC, cadence = LifeCadence.DAILY,
            unit = "kg", targetValue = 75.0, direction = LifeDirection.LOWER_BETTER,
            todayStr = today, nowMs = nowMs
        )
        // 3. CADENCE_DUE (Car oil change — overdue)
        val dueItem = LifeAtlasEngine.createItem(
            id = "d1", title = "Car Oil Change", realm = LifeRealm.HOME_MAINTENANCE,
            trackerType = LifeTrackerType.CADENCE_DUE, cadence = LifeCadence.CUSTOM_DAYS,
            cadenceDays = 90, todayStr = "2026-09-01", nowMs = nowMs
        ).copy(nextDueDate = "2026-12-10")
        // 4. MASTERY (Spanish)
        val mastery = LifeAtlasEngine.createItem(
            id = "s1", title = "Spanish Immersion", realm = LifeRealm.SKILLS_MASTERY,
            trackerType = LifeTrackerType.MASTERY, cadence = LifeCadence.DAILY,
            unit = "%", step = 10.0, targetValue = 100.0, todayStr = today, nowMs = nowMs
        )
        // 5. BUDGET_CAP (Dining out cap $200/mo)
        val cap = LifeAtlasEngine.createItem(
            id = "b1", title = "Dining Out Cap", realm = LifeRealm.MONEY_ASSETS,
            trackerType = LifeTrackerType.BUDGET_CAP, cadence = LifeCadence.MONTHLY,
            unit = "$", step = 25.0, targetValue = 200.0, todayStr = today, nowMs = nowMs
        )
        // 6. COLLECTION (Mental Models)
        val collection = LifeAtlasEngine.createItem(
            id = "col1", title = "Mental Models", realm = LifeRealm.KNOWLEDGE_IDEAS,
            trackerType = LifeTrackerType.COLLECTION, cadence = LifeCadence.ANYTIME,
            linkedNodeId = "node_systems", linkedGoalId = "goal_polymath", linkedResourceId = "book_1",
            todayStr = today, nowMs = nowMs
        )
        // 7. CHECKLIST (Weekly review)
        val checklist = LifeAtlasEngine.createItem(
            id = "chk1", title = "Sunday Reset", realm = LifeRealm.MIND_STILLNESS,
            trackerType = LifeTrackerType.CHECKLIST, cadence = LifeCadence.WEEKLY,
            todayStr = today, nowMs = nowMs
        )

        var items = listOf(counter, metric, dueItem, mastery, cap, collection, checklist)
        var logs = emptyList<com.selfcarehero.nativeapp.domain.LifeAtlasEntry>()

        // Log counter twice today -> 4 glasses
        LifeAtlasEngine.logProgress(items, logs, "c1", today, nowMs + 1, delta = 2.0)!!.let {
            items = it.updatedItems; logs = it.updatedLogs
        }
        LifeAtlasEngine.logProgress(items, logs, "c1", today, nowMs + 2, delta = 2.0)!!.let {
            items = it.updatedItems; logs = it.updatedLogs
        }

        // Log metric yesterday (78.0) and today (76.5) -> trend -1.5 kg & 2-day streak
        LifeAtlasEngine.logProgress(items, logs, "m1", "2026-12-16", nowMs - 86_400_000L, exactValue = 78.0)!!.let {
            items = it.updatedItems; logs = it.updatedLogs
        }
        LifeAtlasEngine.logProgress(items, logs, "m1", today, nowMs + 3, exactValue = 76.5)!!.let {
            items = it.updatedItems; logs = it.updatedLogs
        }

        // Log mastery +60% -> Solid stage
        LifeAtlasEngine.logProgress(items, logs, "s1", today, nowMs + 4, exactValue = 60.0)!!.let {
            items = it.updatedItems; logs = it.updatedLogs
        }

        // Exceed budget cap -> $250 / $200
        LifeAtlasEngine.logProgress(items, logs, "b1", today, nowMs + 5, delta = 250.0)!!.let {
            items = it.updatedItems; logs = it.updatedLogs
        }

        // Log collection entry with rating and note
        LifeAtlasEngine.logProgress(items, logs, "col1", today, nowMs + 6, rating = 5, note = "Inversion principle")!!.let {
            items = it.updatedItems; logs = it.updatedLogs
        }

        // Complete checklist
        LifeAtlasEngine.logProgress(items, logs, "chk1", today, nowMs + 7)!!.let {
            items = it.updatedItems; logs = it.updatedLogs
        }

        val state = AppState(
            nodes = listOf(NodeItem(id = "node_systems", p = "pillar_1", n = "Systems Thinking")),
            roadmapGoals = listOf(RoadmapGoal(id = "goal_polymath", title = "Polymath Year")),
            bookResources = listOf(BookResourceItem(id = "book_1", title = "Poor Charlie's Almanack")),
            lifeAtlasItems = items,
            lifeAtlasLogs = logs
        )

        val summary = LifeAtlasEngine.buildSummary(state, today)
        assertEquals(7, summary.totalActive)
        val byId = summary.snapshots.associateBy { it.item.id }

        assertEquals(4.0, byId["c1"]!!.todayTotal, 0.001)
        assertEquals(0.5f, byId["c1"]!!.progressRatio, 0.01f)

        assertEquals(2, byId["m1"]!!.streakCount)
        assertEquals("-1.5 kg", byId["m1"]!!.trendDeltaLabel)
        assertEquals(listOf(78.0, 76.5), byId["m1"]!!.recentSparkline)

        assertEquals(LifeAtlasDueState.OVERDUE, byId["d1"]!!.dueState)
        assertEquals("7d overdue", byId["d1"]!!.dueBadgeText)

        assertEquals("60%", byId["s1"]!!.primaryDisplayValue)
        assertEquals("Solid", byId["s1"]!!.masteryStageLabel)

        assertEquals(LifeAtlasDueState.CAP_EXCEEDED, byId["b1"]!!.dueState)

        assertEquals("1 entry", byId["col1"]!!.primaryDisplayValue)
        assertTrue(byId["col1"]!!.linkedSummary!!.contains("Skill: Systems Thinking"))
        assertTrue(byId["col1"]!!.linkedSummary!!.contains("Goal: Polymath Year"))
        assertTrue(byId["col1"]!!.linkedSummary!!.contains("Book: Poor Charlie's Almanack"))

        assertEquals(LifeAtlasDueState.ON_TRACK, byId["chk1"]!!.dueState)

        // Reset overdue CADENCE_DUE item -> nextDueDate advances 90 days from today
        val resetOutcome = LifeAtlasEngine.logProgress(items, logs, "d1", today, nowMs + 10)!!
        val resetDue = resetOutcome.updatedItems.first { it.id == "d1" }
        assertEquals("2027-03-17", resetDue.nextDueDate)
    }

    @Test
    fun scalesCleanlyTo1000PlusTrackersWithSearchRealmAndLowEnergyFilters() {
        val realms = LifeRealm.entries
        val types = LifeTrackerType.entries
        val items = (1..1_050).map { i ->
            LifeAtlasEngine.createItem(
                id = "scale_$i",
                title = "Life Tracker #$i ${if (i % 50 == 0) "Passport Renewal" else "Routine"}",
                realm = realms[i % realms.size],
                trackerType = types[i % types.size],
                cadence = if (i % 3 == 0) LifeCadence.DAILY else LifeCadence.MONTHLY,
                priority = if (i <= 25) LifePriority.ESSENTIAL else LifePriority.ACTIVE,
                pinned = i <= 10,
                tags = listOf("batch-${i % 10}", if (i % 50 == 0) "critical-doc" else "general"),
                todayStr = today,
                nowMs = nowMs + i
            )
        }
        val state = AppState(lifeAtlasItems = items)

        val full = LifeAtlasEngine.buildSummary(state, today)
        assertEquals(1_050, full.totalActive)
        assertEquals(12, full.realmsCoveredCount)
        assertEquals(10, full.pinnedCount)
        assertEquals(25, full.essentialCount)

        val searchDocs = LifeAtlasEngine.buildSummary(state, today, searchQuery = "critical-doc")
        assertEquals(21, searchDocs.snapshots.size)

        val lowEnergy = LifeAtlasEngine.buildSummary(state, today, lowEnergyOnly = true)
        assertEquals(25, lowEnergy.snapshots.size)
        assertTrue(lowEnergy.snapshots.all { it.item.pinned || it.item.priority == LifePriority.ESSENTIAL.id })

        val pinnedOnly = LifeAtlasEngine.buildSummary(state, today, viewFilter = LifeAtlasViewFilter.PINNED)
        assertEquals(10, pinnedOnly.snapshots.size)
    }

    @Test
    fun enforcesInputSanitizationSecurityBoundsAndBackwardCompatibleJsonSerialization() {
        val messy = LifeAtlasEngine.createItem(
            id = "sec_1",
            title = "   " + "A".repeat(250),
            realm = LifeRealm.DOCS_ADMIN,
            trackerType = LifeTrackerType.METRIC,
            cadence = LifeCadence.CUSTOM_DAYS,
            cadenceDays = 999_999,
            unit = "units".repeat(15),
            step = Double.NaN,
            targetValue = Double.POSITIVE_INFINITY,
            tags = (1..30).map { "  Tag $it  " } + listOf("tag 1", ""),
            note = "N".repeat(5_000),
            todayStr = today,
            nowMs = nowMs
        )

        assertEquals(120, messy.title.length)
        assertEquals(3650, messy.cadenceDays)
        assertEquals(24, messy.unit.length)
        assertEquals(1.0, messy.step, 0.001)
        assertNull(messy.targetValue)
        assertEquals(12, messy.tags.size)
        assertTrue(messy.tags.first() == "tag-1")
        assertEquals(2_000, messy.note.length)

        // Round-trip through SanctuaryJson (preserves backup & Room v5 blob compatibility)
        val encoded = SanctuaryJson.encodeToString(
            AppState.serializer(),
            AppState(lifeAtlasItems = listOf(messy))
        )
        val decoded = SanctuaryJson.decodeFromString(AppState.serializer(), encoded)
        assertEquals(1, decoded.lifeAtlasItems?.size)
        assertEquals(messy.id, decoded.lifeAtlasItems?.first()?.id)

        // Legacy JSON without lifeAtlasItems/lifeAtlasLogs decodes cleanly to null
        val legacyDecoded = SanctuaryJson.decodeFromString(AppState.serializer(), "{}")
        assertNull(legacyDecoded.lifeAtlasItems)
        assertNull(legacyDecoded.lifeAtlasLogs)
    }

    @Test
    fun uiAndSkillContractsWireLifeAtlasEdgeToEdgeAdaptivePreviewsAndProtectedSchema() {
        val appDir = resolveNativeAppDir()
        val growthSrc = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/GrowthScreen.kt").readText()
        val todaySrc = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/TodayScreen.kt").readText()
        val mainSrc = File(appDir, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").readText()
        val atlasSrc = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/LifeAtlasSection.kt").readText()

        assertTrue("GrowthScreen must route GrowthHub.LIFE_ATLAS", growthSrc.contains("GrowthHub.LIFE_ATLAS -> LifeAtlasHubSection("))
        assertTrue("TodayScreen must include calm Life Atlas pulse strip", todaySrc.contains("key = \"life-atlas-pulse\""))
        assertTrue("MainActivity must call consumeWindowInsets(innerPadding) for edge-to-edge", mainSrc.contains("consumeWindowInsets(innerPadding)"))
        assertTrue("LifeAtlasSection must provide adaptive BoxWithConstraints layout", atlasSrc.contains("BoxWithConstraints"))
        assertTrue("LifeAtlasSection must expose @Preview composables for visual catalog", atlasSrc.contains("@Preview("))
        assertFalse("LifeAtlasSection must not log via android.util.Log", atlasSrc.contains("android.util.Log"))
    }
}
