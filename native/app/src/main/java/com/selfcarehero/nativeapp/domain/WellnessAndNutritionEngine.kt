package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.math.roundToInt

/**
 * Pure domain engine aggregating Nutrition, Hydration, Caffeine Curfew,
 * Sleep Readiness, Personalized Dietary Preference, Tailored Meal Recommendations,
 * and Movement Recovery using existing Life Atlas realms (FOOD_NUTRITION & BODY_VITALS)
 * plus Circadian & Workout signals — keeping Room schema v5 untouched.
 */
enum class DietaryPreference(
    val id: String,
    val label: String,
    val subtitle: String,
    val proteinTargetHintG: Int,
    val categoryKey: String
) {
    BALANCED(
        id = "balanced",
        label = "Balanced",
        subtitle = "Whole foods, steady energy & variety",
        proteinTargetHintG = 110,
        categoryKey = "joy"
    ),
    HIGH_PROTEIN(
        id = "high_protein",
        label = "High-Protein",
        subtitle = "Extra lean protein for strength & recovery",
        proteinTargetHintG = 145,
        categoryKey = "health"
    ),
    PLANT_FORWARD(
        id = "plant_forward",
        label = "Plant-Forward",
        subtitle = "Fiber-rich legumes, greens & whole grains",
        proteinTargetHintG = 95,
        categoryKey = "learning"
    ),
    MEDITERRANEAN(
        id = "mediterranean",
        label = "Mediterranean",
        subtitle = "Olive oil, fish, greens & bright herbs",
        proteinTargetHintG = 115,
        categoryKey = "rest"
    ),
    LIGHT_QUICK(
        id = "light_quick",
        label = "Light & Quick",
        subtitle = "Low-prep gentle nourishment & hydration",
        proteinTargetHintG = 90,
        categoryKey = "relationships"
    );

    companion object {
        fun fromId(raw: String?): DietaryPreference =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: BALANCED
    }
}

data class MealRecommendation(
    val id: String,
    val title: String,
    val mealSlot: String,
    val categoryKey: String,
    val description: String,
    val proteinG: Double,
    val produceServings: Double,
    val waterGlasses: Double,
    val reasonTag: String
)

data class NutritionMetricProgress(
    val blueprintId: String,
    val title: String,
    val unit: String,
    val todayValue: Double,
    val targetValue: Double,
    val isCap: Boolean,
    val isInstalled: Boolean,
    val step: Double
) {
    val ratio: Float
        get() {
            if (targetValue <= 0.0) return 0f
            return (todayValue / targetValue).toFloat().coerceIn(0f, 1f)
        }

    val isMetOrSafe: Boolean
        get() = if (isCap) todayValue <= targetValue else todayValue >= targetValue && targetValue > 0.0
}

data class WellnessAndNutritionSummary(
    val hydration: NutritionMetricProgress,
    val protein: NutritionMetricProgress,
    val produce: NutritionMetricProgress,
    val caffeine: NutritionMetricProgress,
    val sugar: NutritionMetricProgress,
    val homeCookedThisWeek: Int,
    val homeCookedTarget: Int,
    val installedTrackerCount: Int,
    val workoutsThisWeek: Int,
    val wakeTimeStr: String,
    val caffeineCutoffStr: String,
    val sleepWindDownStr: String,
    val wellnessScorePct: Int?,
    val coachingNudge: String,
    val dietaryPreference: DietaryPreference = DietaryPreference.BALANCED,
    val mealRecommendations: List<MealRecommendation> = emptyList()
)

object WellnessAndNutritionEngine {

    const val BP_WATER = "bp_water"
    const val BP_PROTEIN = "bp_protein_grams"
    const val BP_PRODUCE = "bp_veggies_fiber"
    const val BP_CAFFEINE = "bp_caffeine_cap"
    const val BP_SUGAR = "bp_sugar_cap"
    const val BP_HOME_COOKED = "bp_home_cooked"
    const val BP_SLEEP_HOURS = "bp_sleep_hours"

    fun buildSummary(
        state: AppState,
        todayStr: String
    ): WellnessAndNutritionSummary {
        val items = state.lifeAtlasItems.orEmpty().filterNot { it.archived }
        val logs = state.lifeAtlasLogs.orEmpty()
        val weekStart = runCatching {
            DateTimeUtils.addDays(todayStr, -6)
        }.getOrElse { todayStr }
        val rawPref = (state.userSettings?.get("dietaryPreference") as? JsonPrimitive)?.contentOrNull
        val dietaryPref = DietaryPreference.fromId(rawPref)

        fun findTracker(blueprintId: String, titleHint: String): LifeAtlasItem? =
            items.firstOrNull { it.blueprintId == blueprintId }
                ?: items.firstOrNull { it.title.contains(titleHint, ignoreCase = true) }

        fun todaySumFor(item: LifeAtlasItem): Double {
            val todayLogs = logs.filter { it.itemId == item.id && it.dateStr == todayStr }
            if (todayLogs.isEmpty()) {
                return if (item.lastLoggedDate == todayStr) item.currentValue else 0.0
            }
            return if (item.trackerType == LifeTrackerType.METRIC.id) {
                todayLogs.lastOrNull { it.value != null }?.value
                    ?: todayLogs.sumOf { it.delta ?: 0.0 }
            } else {
                todayLogs.sumOf { it.delta ?: it.value ?: 1.0 }
            }.coerceAtLeast(0.0)
        }

        fun buildMetric(
            bpId: String,
            fallbackTitle: String,
            fallbackUnit: String,
            fallbackTarget: Double,
            fallbackStep: Double,
            isCap: Boolean,
            titleHint: String
        ): NutritionMetricProgress {
            val item = findTracker(bpId, titleHint)
            val todayVal = if (item != null) todaySumFor(item) else 0.0
            return NutritionMetricProgress(
                blueprintId = bpId,
                title = item?.title ?: fallbackTitle,
                unit = item?.unit?.takeIf { it.isNotBlank() } ?: fallbackUnit,
                todayValue = todayVal,
                targetValue = item?.targetValue ?: fallbackTarget,
                isCap = isCap,
                isInstalled = item != null,
                step = item?.step?.takeIf { it > 0.0 } ?: fallbackStep
            )
        }

        val hydration = buildMetric(BP_WATER, "Hydration", "glasses", 8.0, 1.0, false, "hydrat")
        val protein = buildMetric(
            BP_PROTEIN,
            "Daily Protein",
            "g",
            dietaryPref.proteinTargetHintG.toDouble(),
            20.0,
            false,
            "protein"
        )
        val produce = buildMetric(BP_PRODUCE, "Fruit & Veggies", "servings", 5.0, 1.0, false, "veggie")
        val caffeine = buildMetric(BP_CAFFEINE, "Caffeine Intake", "mg", 200.0, 50.0, true, "caffeine")
        val sugar = buildMetric(BP_SUGAR, "Added Sugar", "g", 25.0, 5.0, true, "sugar")

        val homeCookedItem = findTracker(BP_HOME_COOKED, "home-cooked")
        val homeCookedWeek = if (homeCookedItem != null) {
            logs.filter { it.itemId == homeCookedItem.id && it.dateStr in weekStart..todayStr }
                .sumOf { d ->
                    val raw = d.delta ?: 1.0
                    if (raw.isFinite()) raw.coerceIn(-1000.0, 1000.0).roundToInt() else 0
                }
                .coerceAtLeast(0)
        } else 0
        val homeCookedTarget = homeCookedItem?.targetValue
            ?.takeIf { it.isFinite() }
            ?.roundToInt()
            ?.coerceAtLeast(1) ?: 10

        val workoutsThisWeek = state.workoutSessions.count { it.date in weekStart..todayStr }
        val cfg = state.circadianConfig ?: CircadianConfig()
        val windows = CircadianSleepEngine.computeCircadianWindows(
            wakeTime = cfg.wakeTimeStr,
            bedTime = cfg.bedTimeStr,
            caffeineCutoffHoursBeforeSleep = cfg.caffeineCutoffHoursBeforeSleep,
            screenCurfewHoursBeforeSleep = cfg.screenCurfewHoursBeforeSleep
        )
        val caffeineCutoffStr = CircadianSleepEngine.formatMinutes(windows.caffeineCutoffMins)
        val sleepWindDownStr = CircadianSleepEngine.formatMinutes(windows.melatoninStartMins)

        val trackedCore = listOf(hydration, protein, produce, caffeine, sugar).filter { it.isInstalled }
        val scorePct = if (trackedCore.isEmpty()) {
            null
        } else {
            val metCount = trackedCore.sumOf { m ->
                val cur = if (m.todayValue.isFinite()) m.todayValue.coerceAtLeast(0.0) else 0.0
                val tgt = if (m.targetValue.isFinite()) m.targetValue else 0.0
                when {
                    m.isCap -> if (cur <= tgt) 1.0 else 0.35
                    tgt <= 0.0 -> 0.5
                    else -> (cur / tgt).let { if (it.isFinite()) it.coerceIn(0.0, 1.0) else 0.0 }
                }
            }
            val rawPct = (metCount / trackedCore.size) * 100.0
            if (rawPct.isFinite()) rawPct.roundToInt().coerceIn(0, 100) else 0
        }

        val safeHydrationToday = if (hydration.todayValue.isFinite()) hydration.todayValue.roundToInt() else 0
        val safeHydrationTarget = if (hydration.targetValue.isFinite()) hydration.targetValue.roundToInt() else 0
        val safeCaffeineTarget = if (caffeine.targetValue.isFinite()) caffeine.targetValue.roundToInt() else 0

        val nudge = when {
            trackedCore.isEmpty() ->
                "Tap any quick log tile below (+1 Glass, +20g Protein, +1 Produce) or log a meal idea to track daily fuel."
            hydration.isInstalled && hydration.todayValue.isFinite() && hydration.todayValue < 4.0 ->
                "Hydration is light today ($safeHydrationToday/$safeHydrationTarget ${hydration.unit}) — a glass of water lifts focus smoothly."
            workoutsThisWeek > 0 && protein.isInstalled && protein.todayValue.isFinite() && protein.targetValue.isFinite() && protein.todayValue < protein.targetValue * 0.6 ->
                "You trained $workoutsThisWeek time(s) this week — add a protein-rich meal to support recovery."
            caffeine.isInstalled && caffeine.todayValue.isFinite() && caffeine.targetValue.isFinite() && caffeine.todayValue > caffeine.targetValue ->
                "Caffeine crossed your ${safeCaffeineTarget}mg cap today. Switch to water or herbal tea before $caffeineCutoffStr."
            produce.isInstalled && produce.todayValue.isFinite() && produce.targetValue.isFinite() && hydration.todayValue.isFinite() && hydration.targetValue.isFinite() &&
                produce.todayValue >= produce.targetValue && hydration.todayValue >= hydration.targetValue ->
                "Strong nourishment rhythm today — hydration and produce targets are both glowing."
            else ->
                "Keep caffeine before $caffeineCutoffStr and protect your $sleepWindDownStr wind-down window."
        }

        val recommendations = buildMealRecommendations(
            pref = dietaryPref,
            hydration = hydration,
            protein = protein,
            produce = produce,
            caffeine = caffeine,
            workoutsThisWeek = workoutsThisWeek,
            caffeineCutoffStr = caffeineCutoffStr
        )

        return WellnessAndNutritionSummary(
            hydration = hydration,
            protein = protein,
            produce = produce,
            caffeine = caffeine,
            sugar = sugar,
            homeCookedThisWeek = homeCookedWeek,
            homeCookedTarget = homeCookedTarget,
            installedTrackerCount = trackedCore.size + (if (homeCookedItem != null) 1 else 0),
            workoutsThisWeek = workoutsThisWeek,
            wakeTimeStr = cfg.wakeTimeStr,
            caffeineCutoffStr = caffeineCutoffStr,
            sleepWindDownStr = sleepWindDownStr,
            wellnessScorePct = scorePct,
            coachingNudge = nudge,
            dietaryPreference = dietaryPref,
            mealRecommendations = recommendations
        )
    }

    private fun buildMealRecommendations(
        pref: DietaryPreference,
        hydration: NutritionMetricProgress,
        protein: NutritionMetricProgress,
        produce: NutritionMetricProgress,
        caffeine: NutritionMetricProgress,
        workoutsThisWeek: Int,
        caffeineCutoffStr: String
    ): List<MealRecommendation> {
        val proteinRemaining = (protein.targetValue - protein.todayValue).coerceAtLeast(0.0)
        val produceRemaining = (produce.targetValue - produce.todayValue).coerceAtLeast(0.0)
        val hydrationLight = hydration.todayValue < 4.0
        val caffeineHigh = caffeine.isInstalled && caffeine.todayValue > caffeine.targetValue
        val recoveryContext = if (workoutsThisWeek > 0 && proteinRemaining > 35.0) {
            "Post-training recovery"
        } else if (proteinRemaining > 40.0) {
            "Closes protein gap"
        } else {
            "Steady anchor"
        }

        val baseMeals = when (pref) {
            DietaryPreference.HIGH_PROTEIN -> listOf(
                MealRecommendation(
                    id = "hp_bowl",
                    title = "Seared Chicken, Edamame & Quinoa Bowl",
                    mealSlot = "Main Meal",
                    categoryKey = "health",
                    description = "Roasted greens, quinoa, avocado & citrus dressing for sustained clean muscle repair.",
                    proteinG = 42.0,
                    produceServings = 2.0,
                    waterGlasses = 1.0,
                    reasonTag = recoveryContext
                ),
                MealRecommendation(
                    id = "hp_yogurt",
                    title = "Greek Yogurt, Hemp Seeds & Berry Parfait",
                    mealSlot = "Quick Fuel",
                    categoryKey = "joy",
                    description = "Zero-cook high-protein snack with antioxidants and slow carbs.",
                    proteinG = 28.0,
                    produceServings = 1.0,
                    waterGlasses = 1.0,
                    reasonTag = "2-min prep"
                ),
                MealRecommendation(
                    id = "hp_eggs",
                    title = "3-Egg Spinach & Feta Fold + Sparkling Mint Water",
                    mealSlot = "Morning / Brunch",
                    categoryKey = "rest",
                    description = "Quick savory plate that steadies mid-day blood sugar and focus.",
                    proteinG = 24.0,
                    produceServings = 2.0,
                    waterGlasses = 1.5,
                    reasonTag = if (hydrationLight) "Hydrating + savory" else "Steady energy"
                )
            )
            DietaryPreference.PLANT_FORWARD -> listOf(
                MealRecommendation(
                    id = "pf_lentil",
                    title = "Warm Spiced Red Lentil & Kale Skillet",
                    mealSlot = "Main Meal",
                    categoryKey = "learning",
                    description = "Turmeric, garlic, spinach, and lemon over brown rice for deep micronutrient density.",
                    proteinG = 26.0,
                    produceServings = 3.0,
                    waterGlasses = 1.0,
                    reasonTag = if (produceRemaining >= 2.0) "Rich in veggies & fiber" else "Plant protein boost"
                ),
                MealRecommendation(
                    id = "pf_tofu",
                    title = "Crispy Tofu, Broccoli & Sesame Brown Rice",
                    mealSlot = "Dinner / Lunch",
                    categoryKey = "health",
                    description = "Firm tofu seared with ginger, edamame, and steamed greens.",
                    proteinG = 32.0,
                    produceServings = 2.0,
                    waterGlasses = 1.0,
                    reasonTag = recoveryContext
                ),
                MealRecommendation(
                    id = "pf_smoothie",
                    title = "Chia, Soy Milk & Cacao Berry Shake",
                    mealSlot = "Afternoon Lift",
                    categoryKey = "joy",
                    description = "Creamy plant omega-3 blend without extra caffeine jitters.",
                    proteinG = 22.0,
                    produceServings = 2.0,
                    waterGlasses = 1.5,
                    reasonTag = if (caffeineHigh) "Caffeine-free before $caffeineCutoffStr" else "Fiber + hydration"
                )
            )
            DietaryPreference.MEDITERRANEAN -> listOf(
                MealRecommendation(
                    id = "med_salmon",
                    title = "Herb Salmon, Chickpea & Tomato Mezze Plate",
                    mealSlot = "Main Meal",
                    categoryKey = "rest",
                    description = "Extra-virgin olive oil, lemon, cucumber, arugula, and roasted chickpeas.",
                    proteinG = 38.0,
                    produceServings = 3.0,
                    waterGlasses = 1.0,
                    reasonTag = recoveryContext
                ),
                MealRecommendation(
                    id = "med_hummus",
                    title = "White Bean Hummus, Crisp Veggies & Pita",
                    mealSlot = "Light Plate",
                    categoryKey = "joy",
                    description = "Bright lemon-tahini spread with cucumber, peppers, and olives.",
                    proteinG = 16.0,
                    produceServings = 2.0,
                    waterGlasses = 1.0,
                    reasonTag = if (produceRemaining >= 2.0) "Lifts produce target" else "Gentle midday fuel"
                ),
                MealRecommendation(
                    id = "med_tea",
                    title = "Sardine & Avocado Toast + Lemon Chamomile",
                    mealSlot = "Omega Lunch",
                    categoryKey = "relationships",
                    description = "Brain-friendly omega-3s on sourdough paired with soothing hydration.",
                    proteinG = 24.0,
                    produceServings = 1.0,
                    waterGlasses = 1.5,
                    reasonTag = if (caffeineHigh) "Calms caffeine load" else "Brain + heart fuel"
                )
            )
            DietaryPreference.LIGHT_QUICK -> listOf(
                MealRecommendation(
                    id = "lq_soup",
                    title = "Miso Tofu Soup with Bok Choy & Scallions",
                    mealSlot = "5-Min Warm Bowl",
                    categoryKey = "relationships",
                    description = "Gentle on digestion, hydrating broth, and warm electrolytes.",
                    proteinG = 18.0,
                    produceServings = 2.0,
                    waterGlasses = 2.0,
                    reasonTag = if (hydrationLight) "Deeply hydrating" else "Zero-stress prep"
                ),
                MealRecommendation(
                    id = "lq_cottage",
                    title = "Cottage Cheese, Cucumber & Sunflower Crunch",
                    mealSlot = "Zero-Cook Plate",
                    categoryKey = "joy",
                    description = "High protein in under two minutes with crisp hydration.",
                    proteinG = 24.0,
                    produceServings = 1.5,
                    waterGlasses = 1.0,
                    reasonTag = "Under 2 min"
                ),
                MealRecommendation(
                    id = "lq_wrap",
                    title = "Hummus, Spinach & Roast Turkey Roll-Up",
                    mealSlot = "Portable Fuel",
                    categoryKey = "health",
                    description = "Clean grab-and-go wrap balanced for steady afternoon focus.",
                    proteinG = 26.0,
                    produceServings = 1.5,
                    waterGlasses = 1.0,
                    reasonTag = recoveryContext
                )
            )
            DietaryPreference.BALANCED -> listOf(
                MealRecommendation(
                    id = "bal_plate",
                    title = "Herb Rice, Roasted Sweet Potato & Grilled Protein",
                    mealSlot = "Balanced Plate",
                    categoryKey = "joy",
                    description = "Quarter complex carbs, quarter lean protein, half colorful greens.",
                    proteinG = 34.0,
                    produceServings = 2.5,
                    waterGlasses = 1.0,
                    reasonTag = recoveryContext
                ),
                MealRecommendation(
                    id = "bal_oats",
                    title = "Overnight Oats with Greek Yogurt & Berries",
                    mealSlot = "Morning Anchor",
                    categoryKey = "health",
                    description = "Slow-release energy, soluble fiber, and easy morning hydration.",
                    proteinG = 24.0,
                    produceServings = 1.5,
                    waterGlasses = 1.0,
                    reasonTag = "Steady morning focus"
                ),
                MealRecommendation(
                    id = "bal_snack",
                    title = "Apple Slices, Nut Butter & Herbal Citrus Tea",
                    mealSlot = "Afternoon Bridge",
                    categoryKey = "rest",
                    description = "Crisp produce + satisfying fats paired with calm caffeine-free hydration.",
                    proteinG = 10.0,
                    produceServings = 1.5,
                    waterGlasses = 2.0,
                    reasonTag = if (caffeineHigh) "Replaces late coffee ($caffeineCutoffStr)" else "Lifts hydration + produce"
                )
            )
        }

        return baseMeals
    }
}
