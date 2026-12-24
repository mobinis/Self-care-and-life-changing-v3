package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.DietaryPreference
import com.selfcarehero.nativeapp.domain.LifeAtlasEntry
import com.selfcarehero.nativeapp.domain.LifeAtlasItem
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.domain.LifeTrackerType
import com.selfcarehero.nativeapp.domain.WellnessAndNutritionEngine
import com.selfcarehero.nativeapp.domain.WorkoutSessionRecord
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WellnessAndNutritionAndWholeAppUiTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
    }

    private fun readMainSource(relativePath: String): String {
        val file = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/$relativePath")
        assertTrue("Expected source file to exist: $relativePath", file.exists())
        return file.readText()
    }

    @Test
    fun wellnessAndNutritionEngineEmptyStateProvidesGentleStarterPrompt() {
        val summary = WellnessAndNutritionEngine.buildSummary(
            state = AppState(circadianConfig = CircadianConfig(wakeTimeStr = "07:00")),
            todayStr = "2026-12-19"
        )
        assertNull(summary.wellnessScorePct)
        assertEquals(0, summary.installedTrackerCount)
        assertEquals(0, summary.workoutsThisWeek)
        assertTrue(summary.coachingNudge.contains("quick log", ignoreCase = true))
        assertFalse(summary.hydration.isInstalled)
        assertFalse(summary.protein.isInstalled)
    }

    @Test
    fun wellnessAndNutritionEngineComputesGoalsCapsAndWorkoutRecoveryNudge() {
        val today = "2026-12-19"
        val items = listOf(
            LifeAtlasItem(
                id = "atlas_water",
                title = "Hydration",
                realm = LifeRealm.FOOD_NUTRITION.id,
                trackerType = LifeTrackerType.COUNTER.id,
                blueprintId = WellnessAndNutritionEngine.BP_WATER,
                targetValue = 8.0,
                unit = "glasses",
                step = 1.0
            ),
            LifeAtlasItem(
                id = "atlas_protein",
                title = "Daily Protein",
                realm = LifeRealm.FOOD_NUTRITION.id,
                trackerType = LifeTrackerType.COUNTER.id,
                blueprintId = WellnessAndNutritionEngine.BP_PROTEIN,
                targetValue = 120.0,
                unit = "g",
                step = 20.0
            ),
            LifeAtlasItem(
                id = "atlas_caffeine",
                title = "Caffeine Intake",
                realm = LifeRealm.FOOD_NUTRITION.id,
                trackerType = LifeTrackerType.COUNTER.id,
                blueprintId = WellnessAndNutritionEngine.BP_CAFFEINE,
                targetValue = 200.0,
                unit = "mg",
                step = 50.0
            )
        )
        val logs = listOf(
            LifeAtlasEntry(id = "e1", itemId = "atlas_water", dateStr = today, delta = 6.0),
            LifeAtlasEntry(id = "e2", itemId = "atlas_protein", dateStr = today, delta = 40.0),
            LifeAtlasEntry(id = "e3", itemId = "atlas_caffeine", dateStr = today, delta = 150.0)
        )
        val workouts = listOf(
            WorkoutSessionRecord(id = "w1", date = today, routineName = "Upper Strength", durationMinutes = 40)
        )

        val summary = WellnessAndNutritionEngine.buildSummary(
            state = AppState(
                lifeAtlasItems = items,
                lifeAtlasLogs = logs,
                workoutSessions = workouts,
                circadianConfig = CircadianConfig(wakeTimeStr = "07:00")
            ),
            todayStr = today
        )

        assertEquals(6.0, summary.hydration.todayValue, 0.01)
        assertEquals(40.0, summary.protein.todayValue, 0.01)
        assertEquals(150.0, summary.caffeine.todayValue, 0.01)
        assertTrue(summary.caffeine.isMetOrSafe)
        assertEquals(1, summary.workoutsThisWeek)
        assertTrue((summary.wellnessScorePct ?: 0) in 60..80)
        assertTrue(summary.coachingNudge.contains("protein", ignoreCase = true))
    }

    @Test
    fun wellnessAndNutritionEngineFlagsCaffeineCapAndHonorsMetricSnapshots() {
        val today = "2026-12-19"
        val water = LifeAtlasItem(
            id = "w1",
            title = "Water Metric",
            realm = LifeRealm.FOOD_NUTRITION.id,
            trackerType = LifeTrackerType.METRIC.id,
            blueprintId = WellnessAndNutritionEngine.BP_WATER,
            targetValue = 8.0
        )
        val produce = LifeAtlasItem(
            id = "p1",
            title = "Veggies",
            realm = LifeRealm.FOOD_NUTRITION.id,
            trackerType = LifeTrackerType.COUNTER.id,
            blueprintId = WellnessAndNutritionEngine.BP_PRODUCE,
            targetValue = 5.0
        )
        val caffeine = LifeAtlasItem(
            id = "c1",
            title = "Caffeine",
            realm = LifeRealm.FOOD_NUTRITION.id,
            trackerType = LifeTrackerType.COUNTER.id,
            blueprintId = WellnessAndNutritionEngine.BP_CAFFEINE,
            targetValue = 200.0
        )
        val summary = WellnessAndNutritionEngine.buildSummary(
            state = AppState(
                lifeAtlasItems = listOf(water, produce, caffeine),
                lifeAtlasLogs = listOf(
                    LifeAtlasEntry(id = "l1", itemId = "w1", dateStr = today, value = 8.0),
                    LifeAtlasEntry(id = "l2", itemId = "p1", dateStr = today, delta = 3.0),
                    LifeAtlasEntry(id = "l3", itemId = "c1", dateStr = today, delta = 260.0)
                )
            ),
            todayStr = today
        )
        assertTrue(summary.hydration.isMetOrSafe)
        assertFalse(summary.caffeine.isMetOrSafe)
        assertTrue(summary.coachingNudge.contains("Caffeine crossed", ignoreCase = true))
    }

    @Test
    fun overhauledScreensUseSemanticColorCodingTabsAndAccessibleDesignPrimitives() {
        val overhauledScreens = listOf(
            "ui/screens/UrgeSurfingScreen.kt",
            "ui/screens/GrowthHubBodyAndMindMap.kt",
            "ui/screens/ElevatedWellbeingAndImpactHubs.kt",
            "ui/screens/InsightsScreen.kt",
            "ui/screens/LifeAtlasSection.kt",
            "ui/screens/ProgressionLabOverhaul.kt",
            "ui/screens/RoadmapHubOverhaul.kt",
            "ui/screens/LifeSystemsSection.kt",
            "ui/screens/BecomingStudioSection.kt",
            "ui/screens/MindMapSection.kt",
            "ui/screens/SkillWorkspaceAndLedgerViews.kt",
            "ui/screens/TimeBlockingReviewAndWeek.kt",
            "ui/screens/GrowthScreen.kt",
            "ui/screens/GrowthVirtuesAndModals.kt",
            "ui/screens/FeynmanRecallSection.kt",
            "ui/screens/FieldbookSection.kt",
            "ui/screens/studio/PluginHubV3Screen.kt",
            "ui/screens/studio/StudioCanvasV3Screen.kt"
        )

        overhauledScreens.forEach { rel ->
            val src = readMainSource(rel)
            assertFalse("$rel must not contain raw Color.White/Black/0x", Regex("""\bColor\.(White|Black)\b|Color\(0x""").containsMatchIn(src))
            assertFalse("$rel must not contain FontWeight.Black", src.contains("FontWeight.Black"))
            val usesKit = src.contains("CairnSectionTitle(") ||
                src.contains("CairnStatPill(") ||
                src.contains("CairnDomainTabStrip(") ||
                src.contains("CairnSubTabBar(") ||
                src.contains("categoryKey =") ||
                src.contains("CategoryIconTile(")
            assertTrue("$rel should apply CairnDesignKit semantic color/tab primitives", usesKit)
        }

        val kit = readMainSource("ui/components/CairnDesignKit.kt")
        assertTrue(kit.contains("fun <T> CairnDomainTabStrip("))
        assertTrue(kit.contains("fun <T> CairnSubTabBar("))
        assertTrue(kit.contains("fun CairnSectionTitle("))
        assertTrue(kit.contains("fun CairnStatPill("))
        assertTrue(kit.contains("heightIn(min = 48.dp)"))
        assertTrue(kit.contains("Role.Tab"))
    }

    @Test
    fun dietaryPreferenceParsingAndProteinTargetsMatchExpectations() {
        assertEquals(DietaryPreference.BALANCED, DietaryPreference.fromId(null))
        assertEquals(DietaryPreference.BALANCED, DietaryPreference.fromId("unknown_plan"))
        assertEquals(DietaryPreference.HIGH_PROTEIN, DietaryPreference.fromId("HIGH_PROTEIN"))
        assertEquals(DietaryPreference.PLANT_FORWARD, DietaryPreference.fromId("plant_forward"))
        assertEquals(DietaryPreference.MEDITERRANEAN, DietaryPreference.fromId("mediterranean"))
        assertEquals(DietaryPreference.LIGHT_QUICK, DietaryPreference.fromId("light_quick"))

        assertEquals(145, DietaryPreference.HIGH_PROTEIN.proteinTargetHintG)
        assertTrue(DietaryPreference.HIGH_PROTEIN.proteinTargetHintG > DietaryPreference.BALANCED.proteinTargetHintG)
        assertEquals(95, DietaryPreference.PLANT_FORWARD.proteinTargetHintG)
        assertEquals(115, DietaryPreference.MEDITERRANEAN.proteinTargetHintG)
        assertEquals(90, DietaryPreference.LIGHT_QUICK.proteinTargetHintG)
    }

    @Test
    fun mealRecommendationsAdaptToDietaryPreferenceWorkoutAndCaffeine() {
        val today = "2026-12-19"
        val caffeineItem = LifeAtlasItem(
            id = "caf_1",
            title = "Caffeine",
            realm = LifeRealm.FOOD_NUTRITION.id,
            trackerType = LifeTrackerType.COUNTER.id,
            blueprintId = WellnessAndNutritionEngine.BP_CAFFEINE,
            targetValue = 200.0
        )

        val seenTitlesByPref = DietaryPreference.entries.associateWith { pref ->
            val summary = WellnessAndNutritionEngine.buildSummary(
                state = AppState(
                    lifeAtlasItems = listOf(caffeineItem),
                    lifeAtlasLogs = listOf(
                        LifeAtlasEntry(id = "e_caf_${pref.id}", itemId = "caf_1", dateStr = today, delta = 250.0)
                    ),
                    workoutSessions = listOf(
                        WorkoutSessionRecord(id = "w_${pref.id}", date = today, routineName = "Strength", durationMinutes = 35)
                    ),
                    userSettings = JsonObject(mapOf("dietaryPreference" to JsonPrimitive(pref.id))),
                    circadianConfig = CircadianConfig(wakeTimeStr = "07:00")
                ),
                todayStr = today
            )
            assertEquals(pref, summary.dietaryPreference)
            assertEquals(3, summary.mealRecommendations.size)
            assertEquals(pref.proteinTargetHintG.toDouble(), summary.protein.targetValue, 0.01)
            assertTrue(summary.mealRecommendations.all { it.title.isNotBlank() && it.proteinG > 0.0 })
            summary.mealRecommendations.map { it.title }.toSet()
        }

        assertEquals(5, seenTitlesByPref.values.distinct().size)
        val plantMeals = WellnessAndNutritionEngine.buildSummary(
            state = AppState(
                lifeAtlasItems = listOf(caffeineItem),
                lifeAtlasLogs = listOf(LifeAtlasEntry(id = "e_pf", itemId = "caf_1", dateStr = today, delta = 240.0)),
                userSettings = JsonObject(mapOf("dietaryPreference" to JsonPrimitive(DietaryPreference.PLANT_FORWARD.id)))
            ),
            todayStr = today
        ).mealRecommendations
        assertTrue(plantMeals.any { it.reasonTag.contains("Caffeine-free", ignoreCase = true) })
    }

    @Test
    fun roadmapTemplatesSupportAllSixDomainsAndCustomOverrides() {
        val now = 1_766_000_000_000L
        val today = "2026-12-19"
        val domains = listOf(
            "book_mastery",
            "calisthenics_foundation",
            "career_deep_work",
            "relationships_circle",
            "financial_clarity",
            "skill_sprint"
        )
        val builtTitles = domains.mapIndexed { idx, key ->
            val (goal, steps) = CrossHubSynergyEngine.buildRoadmapTemplate(
                templateKey = key,
                nowMs = now + idx,
                todayStr = today
            )
            assertTrue("$key goal should have non-blank title", goal.title.isNotBlank())
            assertEquals("$key should seed 3 default steps", 3, steps.size)
            goal.title
        }
        assertEquals(6, builtTitles.distinct().size)

        val (customGoal, customSteps) = CrossHubSynergyEngine.buildRoadmapTemplate(
            templateKey = "career_deep_work",
            nowMs = now + 99,
            todayStr = today,
            customTitle = "Ship Personal Portfolio v2",
            customDescription = "Design and deploy clean case studies.",
            customStepTitles = listOf("Outline 3 case studies", "Write drafts", "Publish site")
        )
        assertEquals("Ship Personal Portfolio v2", customGoal.title)
        assertEquals("Design and deploy clean case studies.", customGoal.description)
        assertEquals(listOf("Outline 3 case studies", "Write drafts", "Publish site"), customSteps.map { it.title })
        assertEquals(listOf(0, 1, 2), customSteps.map { it.order })
    }

    @Test
    fun upgradedCoreScreensAndPanelsUseDesignKitAndZeroKickerWalls() {
        val upgradedAll = listOf(
            "ui/screens/ReflectScreen.kt",
            "ui/screens/RemindersScreen.kt",
            "ui/screens/SettingsScreen.kt",
            "ui/screens/TimeBlockingScreen.kt",
            "ui/screens/TimeBlockingWaveAndDial.kt",
            "ui/screens/TimeBlockingReviewAndWeek.kt",
            "ui/screens/TimeBlockingUnifiedAndHorizon.kt",
            "ui/screens/TodayScreen.kt",
            "ui/screens/FieldbookSection.kt",
            "ui/screens/FieldbookModals.kt",
            "ui/components/ThemeAndSafeguardsPanels.kt",
            "ui/components/LifeToolkitModal.kt"
        )
        val requireKitPrimitives = upgradedAll.toSet() - setOf(
            "ui/screens/TimeBlockingUnifiedAndHorizon.kt",
            "ui/screens/FieldbookModals.kt"
        )

        upgradedAll.forEach { rel ->
            val src = readMainSource(rel)
            assertFalse("$rel must not contain raw Color.White/Black/0x", Regex("""\bColor\.(White|Black)\b|Color\(0x""").containsMatchIn(src))
            assertFalse("$rel must not contain FontWeight.Black", src.contains("FontWeight.Black"))
            assertFalse("$rel must not use CairnSectionKicker", src.contains("CairnSectionKicker"))
            if (rel in requireKitPrimitives) {
                val usesKit = src.contains("CairnSectionTitle(") ||
                    src.contains("CairnStatPill(") ||
                    src.contains("CairnDomainTabStrip(") ||
                    src.contains("CairnSubTabBar(") ||
                    src.contains("categoryKey =") ||
                    src.contains("style.categoryPalette(") ||
                    src.contains("CategoryIconTile(")
                assertTrue("$rel should apply CairnDesignKit semantic styling", usesKit)
            }
        }
    }
}
