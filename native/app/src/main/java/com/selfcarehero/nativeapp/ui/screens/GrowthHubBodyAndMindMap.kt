package com.selfcarehero.nativeapp.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DietaryPreference
import com.selfcarehero.nativeapp.domain.ExerciseItem
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.WeeklyStimulusZone
import com.selfcarehero.nativeapp.domain.WellnessAndNutritionEngine
import com.selfcarehero.nativeapp.domain.WorkoutExerciseLog
import com.selfcarehero.nativeapp.domain.WorkoutRoutineExercise
import com.selfcarehero.nativeapp.domain.WorkoutRoutineTemplate
import com.selfcarehero.nativeapp.domain.WorkoutScienceEngine
import com.selfcarehero.nativeapp.domain.WorkoutSessionRecord
import com.selfcarehero.nativeapp.domain.WorkoutSet
import com.selfcarehero.nativeapp.ui.*
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSegmentBar
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSlider
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role

private fun playSafeCueTone() {
    runCatching {
        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 140)
        tone.release()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalisthenicsWorkoutHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val today = remember { DateTimeUtils.todayStr() }
    var workoutTab by rememberSaveable { mutableStateOf("heatmap") } // heatmap | split | routines | exercises | history
    var patternFilter by rememberSaveable { mutableStateOf("all") }
    var exerciseQuery by remember { mutableStateOf("") }
    var activeTemplateForPlayer by remember { mutableStateOf<WorkoutRoutineTemplate?>(null) }
    var showPlayer by remember { mutableStateOf(false) }
    var showCustomExerciseDialog by remember { mutableStateOf(false) }
    var editExerciseTarget by remember { mutableStateOf<ExerciseItem?>(null) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var editTemplateTarget by remember { mutableStateOf<WorkoutRoutineTemplate?>(null) }
    var expandedCueExerciseIds by remember { mutableStateOf(emptySet<String>()) }
    var confirmDeleteTemplateId by remember { mutableStateOf<String?>(null) }

    val defaultSplit = remember {
        listOf(
            "Mon" to "push",
            "Tue" to "pull",
            "Wed" to "core",
            "Thu" to "push",
            "Fri" to "pull",
            "Sat" to "legs",
            "Sun" to "mobility"
        )
    }
    val savedSplitStr = (appState.userSettings?.get("workoutSplit") as? JsonPrimitive)?.contentOrNull
    val weeklySplit = remember(savedSplitStr) {
        val parsed = savedSplitStr
            ?.split(",")
            ?.mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
            }
            ?.toMap()
            .orEmpty()
        mutableStateListOf<Pair<String, String>>().apply {
            defaultSplit.forEach { (day, fallback) ->
                add(day to (parsed[day] ?: fallback))
            }
        }
    }

    val totalSessions = appState.workoutSessions.size
    val totalReps = appState.workoutSessions.sumOf { it.totalVolumeReps }
    val totalMinutes = appState.workoutSessions.sumOf { it.durationMinutes }
    val totalPrs = remember(appState.exerciseLibrary) {
        appState.exerciseLibrary.count { it.personalBest != null }
    }
    val todayDayKey = remember(today) {
        DateTimeUtils.parseDateISO(today).dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
    }
    val todaySplitPattern = remember(weeklySplit.toList(), todayDayKey) {
        weeklySplit.firstOrNull { it.first.equals(todayDayKey, ignoreCase = true) }?.second ?: "push"
    }
    val targetsById = remember(appState.measurableTargets) { appState.measurableTargets.associateBy { it.id } }
    val skillsById = remember(appState.nodes) { appState.nodes.associateBy { it.id } }

    val patternVolumes = remember(appState.workoutSessions) {
        val patterns = listOf("push", "pull", "legs", "core", "cardio", "mobility")
        patterns.associateWith { pat ->
            appState.workoutSessions.sumOf { sess ->
                sess.exercises.filter { it.pattern == pat }.sumOf { ex ->
                    ex.sets.filter { it.isCompleted }.sumOf { it.reps }
                }
            }
        }
    }

    val balanceReport = remember(appState.workoutSessions) {
        WorkoutScienceEngine.evaluateWeeklyMuscleBalance(appState.workoutSessions)
    }

    fun launchSplitPattern(pattern: String) {
        val matchingTemplate = appState.workoutTemplates.firstOrNull { tpl ->
            tpl.movementPatterns.any { it.equals(pattern, ignoreCase = true) } ||
                tpl.name.contains(pattern, ignoreCase = true)
        }
        if (matchingTemplate != null) {
            activeTemplateForPlayer = matchingTemplate
        } else {
            val matchingExercises = appState.exerciseLibrary.filter { it.pattern.equals(pattern, ignoreCase = true) }
                .ifEmpty { appState.exerciseLibrary.take(3) }
            activeTemplateForPlayer = WorkoutRoutineTemplate(
                id = "split_$pattern",
                name = "${pattern.replaceFirstChar { it.uppercase() }} Split Session",
                description = "Auto-built from your $todayDayKey $pattern split",
                movementPatterns = listOf(pattern),
                estimatedMinutes = 25,
                exercises = matchingExercises.take(4).map { ex ->
                    WorkoutRoutineExercise(
                        exerciseId = ex.id,
                        sets = ex.defaultSets,
                        targetReps = ex.defaultReps,
                        targetWeightKg = ex.defaultWeightKg,
                        restSeconds = ex.defaultRestSeconds
                    )
                }
            )
        }
        showPlayer = true
    }

    val healthPal = style.categoryPalette("health")
    val joyPal = style.categoryPalette("joy")
    val restPal = style.categoryPalette("rest")
    val wellnessSummary = remember(
        appState.lifeAtlasItems,
        appState.lifeAtlasLogs,
        appState.workoutSessions,
        appState.circadianConfig,
        today
    ) {
        WellnessAndNutritionEngine.buildSummary(appState, today)
    }

    SanctuarySectionCard(
        title = "Body, Strength & Daily Fuel",
        subtitle = "Movement balance, workout splits, hydration, protein, and caffeine rhythm.",
        categoryKey = "health",
        icon = CairnIcons.Dumbbell,
        actionLabel = "Quick Start",
        onAction = { activeTemplateForPlayer = null; showPlayer = true }
    ) {
        // 2x2 Color-Coded KPI Pills
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CairnStatPill(
                label = "Workouts Done",
                value = "$totalSessions sessions",
                categoryKey = "health",
                icon = CairnIcons.Dumbbell,
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Total Volume",
                value = "$totalReps reps",
                categoryKey = "deep-work",
                icon = CairnIcons.Zap,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CairnStatPill(
                label = "Active Time",
                value = "${totalMinutes}m logged",
                categoryKey = "learning",
                icon = CairnIcons.Clock,
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Personal Records",
                value = "$totalPrs moves PR'd",
                categoryKey = "joy",
                icon = CairnIcons.Sparkles,
                modifier = Modifier.weight(1f)
            )
        }

        // Today's Target Split Pastel Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(style.smallCorner + 2.dp),
            color = healthPal.soft,
            border = BorderStroke(1.dp, healthPal.border),
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Today's Split ($todayDayKey)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = healthPal.ink
                    )
                    Text(
                        text = if (todaySplitPattern == "rest") {
                            "Active Recovery & Rest Day"
                        } else {
                            "${todaySplitPattern.replaceFirstChar { it.uppercase() }} Training Focus"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = balanceReport.whoSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                CairnPrimaryButton(
                    onClick = {
                        if (todaySplitPattern == "rest") launchSplitPattern("mobility")
                        else launchSplitPattern(todaySplitPattern)
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (todaySplitPattern == "rest") "Mobility" else "Start Split",
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnPrimaryButton(
                onClick = {
                    activeTemplateForPlayer = null
                    showPlayer = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Quick Workout", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            CairnSecondaryButton(
                onClick = {
                    editTemplateTarget = null
                    showTemplateDialog = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("New Routine", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        CairnDomainTabStrip(
            items = listOf(
                CairnDomainTabItem("heatmap", "Muscle Map", "health", CairnIcons.Dumbbell),
                CairnDomainTabItem("fuel", "Fuel & Nutrition", "joy", CairnIcons.Utensils),
                CairnDomainTabItem("split", "Weekly Split", "deep-work", CairnIcons.Calendar),
                CairnDomainTabItem("routines", "Routines", "systems", CairnIcons.Layers, appState.workoutTemplates.size),
                CairnDomainTabItem("exercises", "Exercises", "learning", CairnIcons.BookOpen, appState.exerciseLibrary.size),
                CairnDomainTabItem("history", "History", "rest", CairnIcons.Clock, totalSessions)
            ),
            selectedValue = workoutTab,
            onSelect = { workoutTab = it }
        )

        when (workoutTab) {
            "fuel" -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(style.smallCorner + 2.dp),
                    color = joyPal.soft,
                    border = BorderStroke(1.dp, joyPal.border),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                CategoryIconTile(category = "food", size = CategoryTileSize.SM) { tint ->
                                    Icon(CairnIcons.Utensils, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                                }
                                Column {
                                    Text(
                                        text = "Daily Fuel & Hydration",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = joyPal.ink
                                    )
                                    Text(
                                        text = "Caffeine cutoff ${wellnessSummary.caffeineCutoffStr} · Wind-down ${wellnessSummary.sleepWindDownStr}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = joyPal.ink.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            if (wellnessSummary.wellnessScorePct != null) {
                                CairnTagBadge(
                                    text = "${wellnessSummary.wellnessScorePct}% fuel",
                                    tint = joyPal.ink,
                                    background = style.surface,
                                    border = joyPal.border
                                )
                            }
                        }
                        Text(
                            text = wellnessSummary.coachingNudge,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                    }
                }

                // 2x2 Fuel Snapshot Pills
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnStatPill(
                        label = wellnessSummary.hydration.title,
                        value = "${wellnessSummary.hydration.todayValue.roundToInt()} / ${wellnessSummary.hydration.targetValue.roundToInt()} ${wellnessSummary.hydration.unit}",
                        categoryKey = "rest",
                        icon = CairnIcons.Waves,
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = wellnessSummary.protein.title,
                        value = "${wellnessSummary.protein.todayValue.roundToInt()} / ${wellnessSummary.protein.targetValue.roundToInt()} ${wellnessSummary.protein.unit}",
                        categoryKey = "health",
                        icon = CairnIcons.Dumbbell,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnStatPill(
                        label = wellnessSummary.produce.title,
                        value = "${wellnessSummary.produce.todayValue.roundToInt()} / ${wellnessSummary.produce.targetValue.roundToInt()} ${wellnessSummary.produce.unit}",
                        categoryKey = "joy",
                        icon = CairnIcons.Sparkles,
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Caffeine Cap",
                        value = "${wellnessSummary.caffeine.todayValue.roundToInt()} / ${wellnessSummary.caffeine.targetValue.roundToInt()} mg",
                        categoryKey = "deep-work",
                        icon = CairnIcons.Clock,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 1-Tap Fuel Check-In Chips (auto-installs Life Atlas trackers when tapped)
                Text(
                    text = "Quick Fuel Check-In (auto-syncs Life Atlas)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = { viewModel.quickLogAtlasBlueprint(WellnessAndNutritionEngine.BP_WATER, delta = 1.0, note = "1 glass of water") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+1 Water Glass", style = MaterialTheme.typography.labelMedium) }
                    CairnSecondaryButton(
                        onClick = { viewModel.quickLogAtlasBlueprint(WellnessAndNutritionEngine.BP_PROTEIN, delta = 20.0, note = "20g protein meal/snack") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+20g Protein", style = MaterialTheme.typography.labelMedium) }
                    CairnSecondaryButton(
                        onClick = { viewModel.quickLogAtlasBlueprint(WellnessAndNutritionEngine.BP_PRODUCE, delta = 1.0, note = "Fruit or vegetable serving") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+1 Veggie / Fruit", style = MaterialTheme.typography.labelMedium) }
                    CairnSecondaryButton(
                        onClick = { viewModel.quickLogAtlasBlueprint(WellnessAndNutritionEngine.BP_CAFFEINE, delta = 50.0, note = "Tea / espresso / coffee") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+50mg Caffeine", style = MaterialTheme.typography.labelMedium) }
                    CairnSecondaryButton(
                        onClick = { viewModel.quickLogAtlasBlueprint(WellnessAndNutritionEngine.BP_SUGAR, delta = 5.0, note = "Sweet treat or drink") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+5g Sugar", style = MaterialTheme.typography.labelMedium) }
                    CairnSecondaryButton(
                        onClick = { viewModel.quickLogAtlasBlueprint(WellnessAndNutritionEngine.BP_HOME_COOKED, delta = 1.0, note = "Home-cooked nourishing meal") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+1 Home Meal", style = MaterialTheme.typography.labelMedium) }
                }

                // Visual Progress Rows
                listOf(
                    Triple(wellnessSummary.hydration, "rest", wellnessSummary.hydration.ratio),
                    Triple(wellnessSummary.protein, "health", wellnessSummary.protein.ratio),
                    Triple(wellnessSummary.produce, "joy", wellnessSummary.produce.ratio),
                    Triple(wellnessSummary.caffeine, "deep-work", wellnessSummary.caffeine.ratio),
                    Triple(wellnessSummary.sugar, "relationships", wellnessSummary.sugar.ratio)
                ).forEach { (metric, catKey, progress) ->
                    val pal = style.categoryPalette(catKey)
                    val overCap = metric.isCap && metric.todayValue > metric.targetValue
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (metric.isCap) "${metric.title} (cap)" else metric.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "${metric.todayValue.roundToInt()} / ${metric.targetValue.roundToInt()} ${metric.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = if (overCap) style.danger else pal.ink
                            )
                        }
                        CairnProgressTrack(
                            progress = progress,
                            height = 7.dp,
                            indicatorColor = if (overCap) style.danger else pal.main,
                            trackColor = style.lineStrong,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Home-cooked meals this week: ${wellnessSummary.homeCookedThisWeek} / ${wellnessSummary.homeCookedTarget}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    CairnTagBadge(
                        text = "${wellnessSummary.workoutsThisWeek} workouts (7d)",
                        tint = restPal.ink,
                        background = restPal.soft,
                        border = restPal.border
                    )
                }

                HorizontalDivider(color = style.line)

                // Personalized Nutrition Preference Selector
                CairnSectionTitle(
                    title = "Nutrition Focus & Meal Ideas",
                    subtitle = wellnessSummary.dietaryPreference.subtitle,
                    categoryKey = wellnessSummary.dietaryPreference.categoryKey,
                    icon = CairnIcons.Utensils,
                    badgeText = wellnessSummary.dietaryPreference.label
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DietaryPreference.entries.forEach { pref ->
                        CairnSelectChip(
                            label = pref.label,
                            selected = wellnessSummary.dietaryPreference == pref,
                            onClick = { viewModel.setDietaryPreference(pref.id) },
                            categoryKey = pref.categoryKey
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    wellnessSummary.mealRecommendations.forEach { meal ->
                        val mPal = style.categoryPalette(meal.categoryKey)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(style.smallCorner + 2.dp),
                            color = mPal.soft.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, mPal.border),
                            tonalElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "${meal.mealSlot} · ${meal.reasonTag}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = mPal.ink
                                        )
                                        Text(
                                            text = meal.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text
                                        )
                                    }
                                    CairnSecondaryButton(
                                        onClick = { viewModel.logMealFuelBoost(meal) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Log Meal", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(
                                    text = meal.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CairnTagBadge(
                                        text = "+${meal.proteinG.roundToInt()}g protein",
                                        tint = healthPal.ink,
                                        background = style.surface,
                                        border = healthPal.border
                                    )
                                    CairnTagBadge(
                                        text = "+${meal.produceServings} produce",
                                        tint = joyPal.ink,
                                        background = style.surface,
                                        border = joyPal.border
                                    )
                                    CairnTagBadge(
                                        text = "+${meal.waterGlasses} water",
                                        tint = restPal.ink,
                                        background = style.surface,
                                        border = restPal.border
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "heatmap" -> {
                InteractiveCalisthenicsBodyMapSection(
                    sessions = appState.workoutSessions,
                    balanceReport = balanceReport,
                    onFilterRoutineByPattern = { pat ->
                        patternFilter = pat
                        workoutTab = "exercises"
                    }
                )
                Text("Weekly Muscle Training Balance", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = healthPal.ink)
                val primaryColor = style.ember
                val passColor = style.ok
                val warnColor = if (style.isDark) InkEmberDarkWarn else CairnStatusWarn
                val trackColor = style.lineStrong
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    balanceReport.groups.forEach { g ->
                        val ratio = (g.weeklySets.toFloat() / 20f).coerceIn(0f, 1f)
                        val barColor = when (g.stimulusZone) {
                            WeeklyStimulusZone.OPTIMAL_10_20 -> passColor
                            WeeklyStimulusZone.HIGH_20_PLUS -> warnColor
                            else -> primaryColor
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(g.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text(
                                    "${g.weeklySets} sets • ${g.zoneLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .semantics {
                                        contentDescription = "${g.label}: ${g.weeklySets} weekly sets, ${g.zoneLabel}"
                                    }
                            ) {
                                drawRoundRect(color = trackColor, size = size)
                                if (ratio > 0f) {
                                    drawRoundRect(color = barColor, size = size.copy(width = size.width * ratio))
                                }
                            }
                        }
                    }
                }
                Text("ALL-TIME PATTERN REPS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                val maxReps = max(1, patternVolumes.values.maxOrNull() ?: 1)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    patternVolumes.forEach { (pat, reps) ->
                        val ratio = (reps.toFloat() / maxReps).coerceIn(0f, 1f)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                pat.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.width(68.dp)
                            )
                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .semantics { contentDescription = "${pat.uppercase()}: $reps reps" }
                            ) {
                                drawRoundRect(color = trackColor, size = size)
                                if (ratio > 0f) {
                                    drawRoundRect(
                                        color = primaryColor,
                                        size = size.copy(width = size.width * ratio)
                                    )
                                }
                            }
                            Text(
                                "$reps reps",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2,
                                modifier = Modifier.width(60.dp)
                            )
                        }
                    }
                }
            }
            "split" -> {
                val options = listOf("push", "pull", "legs", "core", "cardio", "mobility", "rest")
                weeklySplit.forEachIndexed { idx, (day, currentPat) ->
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = day,
                                fontWeight = FontWeight.SemiBold,
                                color = if (day.equals(todayDayKey, true)) style.emberText else style.text
                            )
                            if (currentPat != "rest") {
                                CairnSecondaryButton(
                                    onClick = { launchSplitPattern(currentPat) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Start $currentPat", style = MaterialTheme.typography.labelSmall) }
                            } else {
                                CairnTagBadge(text = "Rest Day")
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            options.forEach { opt ->
                                CairnSelectChip(
                                    label = opt,
                                    selected = currentPat == opt,
                                    onClick = {
                                        weeklySplit[idx] = day to opt
                                        viewModel.saveWorkoutWeeklySplit(weeklySplit.toMap())
                                    },
                                    isEmberHighlight = true
                                )
                            }
                        }
                    }
                }
            }
            "routines" -> {
                if (appState.workoutTemplates.isEmpty()) {
                    Text("No saved workout templates yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
                appState.workoutTemplates.forEach { tpl ->
                    val linkedTarget = tpl.linkedTargetId?.let { targetsById[it] }
                    val linkedSkill = tpl.linkedSkillId?.let { skillsById[it] }
                    CairnSunkenBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(tpl.name, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text(
                                    "${tpl.exercises.size} exercises • ~${tpl.estimatedMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            CairnPrimaryButton(
                                onClick = { activeTemplateForPlayer = tpl; showPlayer = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) { Text("Start", fontSize = 11.sp) }
                        }
                        if (tpl.description.isNotBlank()) {
                            Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                        if (linkedTarget != null || linkedSkill != null || !tpl.warmupNotes.isNullOrBlank()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (linkedTarget != null) {
                                    CairnTagBadge(text = "Target: ${linkedTarget.title}", isEmber = true)
                                }
                                if (linkedSkill != null) {
                                    CairnTagBadge(text = "Skill: ${linkedSkill.n}")
                                }
                                if (!tpl.warmupNotes.isNullOrBlank()) {
                                    CairnTagBadge(text = "Warmup: ${tpl.warmupNotes}")
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            CairnSecondaryButton(
                                onClick = {
                                    editTemplateTarget = tpl
                                    showTemplateDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Edit Routine", style = MaterialTheme.typography.labelSmall) }
                            if (tpl.isCustom == true) {
                                if (confirmDeleteTemplateId == tpl.id) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.deleteWorkoutTemplate(tpl.id)
                                            confirmDeleteTemplateId = null
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) { Text("Confirm Delete", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                                } else {
                                    IconButton(
                                        onClick = { confirmDeleteTemplateId = tpl.id },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Trash2, contentDescription = "Delete Routine ${tpl.name}", tint = style.danger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "exercises" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = exerciseQuery,
                        onValueChange = { exerciseQuery = it },
                        label = { Text("Search exercise or muscle") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSecondaryButton(onClick = { showCustomExerciseDialog = true }) {
                        Text("+ Custom")
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("all", "push", "pull", "legs", "core", "cardio", "mobility").forEach { pat ->
                        CairnSelectChip(
                            label = pat.uppercase(),
                            selected = patternFilter == pat,
                            onClick = { patternFilter = pat },
                            isEmberHighlight = true
                        )
                    }
                }
                val filtered = appState.exerciseLibrary.filter { ex ->
                    (patternFilter == "all" || ex.pattern == patternFilter) &&
                        (exerciseQuery.isBlank() || ex.name.contains(exerciseQuery, true) || ex.primaryMuscle.contains(exerciseQuery, true))
                }
                if (filtered.isEmpty()) {
                    Text(
                        "No exercises match \"$exerciseQuery\" under ${patternFilter.uppercase()}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                filtered.take(25).forEach { ex ->
                    val cuesExpanded = ex.id in expandedCueExerciseIds
                    CairnSunkenBox {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(ex.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text)
                                Text(
                                    "Primary: ${ex.primaryMuscle} (${ex.equipment})${ex.defaultWeightKg?.let { " • Default ${it} kg" } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                            CairnTagBadge(text = "${ex.pattern.uppercase()} • ${ex.defaultSets}x${ex.defaultReps}", isEmber = true)
                        }
                        if (ex.personalBest != null) {
                            val pb = ex.personalBest
                            val pbSummary = buildList {
                                pb.maxReps?.let { add("$it reps") }
                                pb.maxWeightKg?.let { add("$it kg") }
                            }.joinToString(" · ")
                            if (pbSummary.isNotBlank()) {
                                CairnTagBadge(text = "PR: $pbSummary", tint = style.ok, border = style.ok.copy(alpha = 0.4f))
                            }
                        }
                        if (ex.formCues.isNotEmpty()) {
                            Text(
                                text = "Form Cue: ${ex.formCues.first()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text
                            )
                            if (cuesExpanded && ex.formCues.size > 1) {
                                ex.formCues.drop(1).forEach { cue ->
                                    Text("• $cue", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (ex.formCues.size > 1) {
                                CairnSecondaryButton(
                                    onClick = {
                                        expandedCueExerciseIds = if (cuesExpanded) expandedCueExerciseIds - ex.id else expandedCueExerciseIds + ex.id
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text(if (cuesExpanded) "Hide Cues" else "All Cues (${ex.formCues.size})", style = MaterialTheme.typography.labelSmall) }
                            }
                            CairnSecondaryButton(
                                onClick = { editExerciseTarget = ex },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Edit Cues / Weight", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
            "history" -> {
                if (appState.workoutSessions.isEmpty()) {
                    Text("Complete a workout to see your session logs & personal bests.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
                appState.workoutSessions.take(15).forEach { sess ->
                    CairnSunkenBox {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(CairnIcons.Dumbbell, contentDescription = null, tint = style.emberText, modifier = Modifier.size(16.dp))
                                    Text(sess.routineName, fontWeight = FontWeight.SemiBold, color = style.text)
                                }
                                Text(
                                    "${sess.date} • ${sess.durationMinutes}m • ${sess.totalVolumeReps} reps${if (sess.totalVolumeKg > 0.0) " • ${sess.totalVolumeKg.roundToInt()} kg vol" else ""}${sess.overallRpe?.let { " • RPE $it" } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            CairnTagBadge(text = "+${sess.xpEarned} XP", isEmber = true)
                        }
                        if (!sess.newPersonalBests.isNullOrEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                sess.newPersonalBests.forEach { pr ->
                                    CairnTagBadge(text = "New PR: $pr", tint = style.ok, border = style.ok.copy(alpha = 0.45f))
                                }
                            }
                        }
                        if (!sess.notes.isNullOrBlank()) {
                            Text(sess.notes, style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                    }
                }
            }
        }
    }

    if (showPlayer) {
        WorkoutPlayerDialog(
            template = activeTemplateForPlayer,
            exerciseLibrary = appState.exerciseLibrary,
            prepDefault = appState.workoutTimerConfig?.preparationSeconds ?: 15,
            restDefault = appState.workoutTimerConfig?.restSeconds ?: 45,
            onDismiss = { showPlayer = false },
            onSaveSession = { name, mins, logs, notes, overallRpe ->
                viewModel.saveWorkoutSession(
                    routineName = name,
                    durationMinutes = mins,
                    exercises = logs,
                    notes = notes,
                    overallRpe = overallRpe,
                    routineId = activeTemplateForPlayer?.id
                )
                showPlayer = false
            }
        )
    }

    if (showCustomExerciseDialog) {
        CustomExerciseDialog(
            onDismiss = { showCustomExerciseDialog = false },
            onSave = { name, pat, muscle, eq, sets, reps, cues, weightKg ->
                viewModel.addCustomExercise(name, pat, muscle, eq, sets, reps, cues, weightKg)
            }
        )
    }

    editExerciseTarget?.let { exTarget ->
        EditExerciseCuesDialog(
            exercise = exTarget,
            onDismiss = { editExerciseTarget = null },
            onSave = { updated ->
                viewModel.updateExerciseItem(updated)
                editExerciseTarget = null
            }
        )
    }

    if (showTemplateDialog) {
        WorkoutTemplateDialog(
            initial = editTemplateTarget,
            exercises = appState.exerciseLibrary,
            targets = appState.measurableTargets.filter { it.status == "active" },
            skills = appState.nodes.filter { it.p != "0" && it.isArchived != true },
            onDismiss = { showTemplateDialog = false; editTemplateTarget = null },
            onSave = { name, desc, mins, picked, targetId, skillId, warmup, cooldown ->
                val existing = editTemplateTarget
                if (existing != null) {
                    viewModel.updateWorkoutTemplate(
                        existing.copy(
                            name = name.trim(),
                            description = desc.trim(),
                            estimatedMinutes = mins,
                            exercises = picked,
                            linkedTargetId = targetId,
                            linkedSkillId = skillId,
                            warmupNotes = warmup,
                            cooldownNotes = cooldown
                        )
                    )
                } else {
                    viewModel.addWorkoutTemplate(name, desc, mins, picked, targetId, skillId, warmup, cooldown)
                }
                showTemplateDialog = false
                editTemplateTarget = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutPlayerDialog(
    template: WorkoutRoutineTemplate?,
    exerciseLibrary: List<ExerciseItem>,
    prepDefault: Int,
    restDefault: Int,
    onDismiss: () -> Unit,
    onSaveSession: (routineName: String, durationMinutes: Int, exercises: List<WorkoutExerciseLog>, notes: String?, overallRpe: Double?) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val today = remember { DateTimeUtils.todayStr() }

    var routineName by remember { mutableStateOf(template?.name ?: "Calisthenics Strength Session") }
    var phase by remember { mutableStateOf("prep") } // prep | work | rest | complete
    var timerRunning by remember { mutableStateOf(false) }
    var soundEnabled by remember { mutableStateOf(true) }
    var remainingSeconds by remember { mutableIntStateOf(prepDefault.coerceIn(5, 60)) }
    var elapsedTotalSeconds by remember { mutableIntStateOf(0) }
    var selectedExIdx by remember { mutableIntStateOf(0) }
    var showFormCues by remember { mutableStateOf(true) }
    var showAddExercisePicker by remember { mutableStateOf(false) }
    var showFinishConfirm by remember { mutableStateOf(false) }
    var overallRpe by remember { mutableFloatStateOf(7.5f) }
    var notes by remember { mutableStateOf("") }

    val exerciseLogs = remember {
        mutableStateListOf<WorkoutExerciseLog>().apply {
            val seed = if (template != null && template.exercises.isNotEmpty()) {
                template.exercises.map { tex ->
                    val ex = exerciseLibrary.firstOrNull { it.id == tex.exerciseId }
                    WorkoutExerciseLog(
                        exerciseId = tex.exerciseId,
                        exerciseName = ex?.name ?: tex.exerciseId,
                        pattern = ex?.pattern ?: "push",
                        icon = ex?.icon ?: "💪",
                        sets = (1..tex.sets).map { s -> WorkoutSet(s, tex.targetReps, tex.targetWeightKg ?: ex?.defaultWeightKg ?: 0.0, false) }
                    )
                }
            } else {
                exerciseLibrary.take(3).map { ex ->
                    WorkoutExerciseLog(
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        pattern = ex.pattern,
                        icon = ex.icon,
                        sets = (1..ex.defaultSets).map { s -> WorkoutSet(s, ex.defaultReps, ex.defaultWeightKg ?: 0.0, false) }
                    )
                }
            }
            addAll(seed)
        }
    }

    LaunchedEffect(timerRunning, phase) {
        while (timerRunning && phase != "complete") {
            delay(1000L)
            elapsedTotalSeconds++
            if (remainingSeconds > 1) {
                remainingSeconds--
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (soundEnabled) playSafeCueTone()
                when (phase) {
                    "prep" -> {
                        phase = "work"
                        remainingSeconds = 45
                    }
                    "work" -> {
                        phase = "rest"
                        remainingSeconds = restDefault.coerceIn(10, 180)
                    }
                    "rest" -> {
                        phase = "work"
                        remainingSeconds = 45
                    }
                }
            }
        }
    }

    val safeIdx = selectedExIdx.coerceIn(0, max(0, exerciseLogs.size - 1))
    val currentLog = exerciseLogs.getOrNull(safeIdx)
    val libraryExercise = currentLog?.let { l -> exerciseLibrary.firstOrNull { it.id == l.exerciseId } }
    val totalSetsCount = exerciseLogs.sumOf { it.sets.size }
    val completedSetsCount = exerciseLogs.sumOf { log -> log.sets.count { it.isCompleted } }
    val elapsedLabel = "%02d:%02d".format(java.util.Locale.US, elapsedTotalSeconds / 60, elapsedTotalSeconds % 60)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Sticky-style Header: Elapsed time + Sets progress + Sound toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Workout Player",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "$elapsedLabel · Sets $completedSetsCount/$totalSetsCount · ${phase.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.emberText
                        )
                    }
                    IconButton(
                        onClick = { soundEnabled = !soundEnabled },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) CairnIcons.Volume2 else CairnIcons.VolumeX,
                            contentDescription = if (soundEnabled) "Mute timer cues" else "Enable timer cues",
                            tint = if (soundEnabled) style.emberText else style.text3,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = routineName,
                    onValueChange = { routineName = it },
                    label = { Text("Session Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Interactive Prep / Work / Rest Timer Banner
                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = style.emberSoft,
                    border = BorderStroke(1.dp, style.ember.copy(alpha = 0.45f)),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = when (phase) {
                                        "prep" -> "PREPARE FOR SET"
                                        "rest" -> "REST RECOVERY"
                                        else -> "WORK SET"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.emberText
                                )
                                Text(
                                    text = "${remainingSeconds}s",
                                    fontSize = 26.sp,
                                    fontFamily = CairnMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = style.text
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CairnPrimaryButton(onClick = { timerRunning = !timerRunning }) {
                                    Icon(if (timerRunning) CairnIcons.Pause else CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (timerRunning) "Pause" else "Start")
                                }
                                CairnSecondaryButton(
                                    onClick = {
                                        phase = if (phase == "rest") "work" else "rest"
                                        remainingSeconds = if (phase == "rest") restDefault.coerceIn(10, 180) else 45
                                    }
                                ) { Text(if (phase == "rest") "Skip Rest" else "Rest") }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnSecondaryButton(
                                onClick = { remainingSeconds = max(3, remainingSeconds - 15) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) { Text("-15s", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = { remainingSeconds += 15 },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) { Text("+15s", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = { remainingSeconds += 30 },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) { Text("+30s", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }

                // Horizontal Exercise Stepper + Mid-Workout Add
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    exerciseLogs.forEachIndexed { idx, log ->
                        val doneInEx = log.sets.count { it.isCompleted }
                        CairnSelectChip(
                            label = "${idx + 1}. ${log.exerciseName} ($doneInEx/${log.sets.size})",
                            selected = idx == safeIdx,
                            onClick = { selectedExIdx = idx },
                            isEmberHighlight = true
                        )
                    }
                    CairnSecondaryButton(
                        onClick = { showAddExercisePicker = !showAddExercisePicker },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("+ Add Exercise", style = MaterialTheme.typography.labelSmall) }
                }

                if (showAddExercisePicker) {
                    CairnSunkenBox {
                        Text("Add exercise to session", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            exerciseLibrary.take(10).forEach { ex ->
                                CairnSelectChip(
                                    label = ex.name,
                                    selected = false,
                                    onClick = {
                                        exerciseLogs.add(
                                            WorkoutExerciseLog(
                                                exerciseId = ex.id,
                                                exerciseName = ex.name,
                                                pattern = ex.pattern,
                                                icon = ex.icon,
                                                sets = (1..ex.defaultSets).map { s ->
                                                    WorkoutSet(s, ex.defaultReps, ex.defaultWeightKg ?: 0.0, false)
                                                }
                                            )
                                        )
                                        selectedExIdx = exerciseLogs.lastIndex
                                        showAddExercisePicker = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Active Exercise Card (360dp spacious 2-row sets)
                if (currentLog != null) {
                    CairnSunkenBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentLog.exerciseName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                val pb = libraryExercise?.personalBest
                                Text(
                                    text = if (pb != null) {
                                        "PR to beat: ${pb.maxReps ?: 0} reps${pb.maxWeightKg?.let { " · ${it} kg" } ?: ""}"
                                    } else {
                                        "First recorded PR benchmark — log clean reps!"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.emberText
                                )
                            }
                            if (libraryExercise?.formCues?.isNotEmpty() == true) {
                                CairnSecondaryButton(
                                    onClick = { showFormCues = !showFormCues },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) { Text(if (showFormCues) "Hide Cues" else "Form Cues", style = MaterialTheme.typography.labelSmall) }
                            }
                        }

                        if (showFormCues && libraryExercise?.formCues?.isNotEmpty() == true) {
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = style.surface,
                                border = BorderStroke(1.dp, style.line),
                                tonalElevation = 0.dp
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Biomechanical form cues", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                                    libraryExercise.formCues.forEach { cue ->
                                        Text("• $cue", style = MaterialTheme.typography.labelSmall, color = style.text)
                                    }
                                }
                            }
                        }

                        // Spacious 2-Row Per-Set Cards (prevents 360dp overlap between Weight + and Log!)
                        currentLog.sets.forEachIndexed { setIdx, st ->
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = if (st.isCompleted) style.emberSoft else style.surface,
                                border = BorderStroke(1.dp, if (st.isCompleted) style.ember.copy(alpha = 0.45f) else style.line),
                                tonalElevation = 0.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Row 1: Set number + 1-tap Log button + Remove
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "SET #${st.setNumber}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = CairnMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = if (st.isCompleted) style.emberText else style.text
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (currentLog.sets.size > 1) {
                                                IconButton(
                                                    onClick = {
                                                        val updatedSets = currentLog.sets.filterIndexed { i, _ -> i != setIdx }
                                                            .mapIndexed { i, item -> item.copy(setNumber = i + 1) }
                                                        exerciseLogs[safeIdx] = currentLog.copy(sets = updatedSets)
                                                    },
                                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                ) {
                                                    Icon(CairnIcons.Trash2, contentDescription = "Remove set ${st.setNumber}", tint = style.danger, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            if (st.isCompleted) {
                                                CairnPrimaryButton(
                                                    onClick = {
                                                        val updatedSets = currentLog.sets.toMutableList()
                                                        updatedSets[setIdx] = st.copy(isCompleted = false, completedAt = null)
                                                        exerciseLogs[safeIdx] = currentLog.copy(sets = updatedSets)
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Logged", fontSize = 11.sp)
                                                }
                                            } else {
                                                CairnSecondaryButton(
                                                    onClick = {
                                                        val updatedSets = currentLog.sets.toMutableList()
                                                        updatedSets[setIdx] = st.copy(isCompleted = true, completedAt = System.currentTimeMillis())
                                                        exerciseLogs[safeIdx] = currentLog.copy(sets = updatedSets)
                                                        phase = "rest"
                                                        remainingSeconds = restDefault.coerceIn(10, 180)
                                                        timerRunning = true
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                                ) { Text("Log Set", fontSize = 11.sp) }
                                            }
                                        }
                                    }

                                    // Row 2: Full-width Reps stepper + Weight kg stepper
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Reps stepper
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            CairnSecondaryButton(
                                                onClick = {
                                                    val updatedSets = currentLog.sets.toMutableList()
                                                    updatedSets[setIdx] = st.copy(reps = max(1, st.reps - 1))
                                                    exerciseLogs[safeIdx] = currentLog.copy(sets = updatedSets)
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                                            ) { Text("-", modifier = Modifier.semantics { contentDescription = "Decrease reps for ${currentLog.exerciseName} set ${st.setNumber}" }) }
                                            Text(
                                                text = "${st.reps}r",
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CairnMonoFamily,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.text
                                            )
                                            CairnSecondaryButton(
                                                onClick = {
                                                    val updatedSets = currentLog.sets.toMutableList()
                                                    updatedSets[setIdx] = st.copy(reps = st.reps + 1)
                                                    exerciseLogs[safeIdx] = currentLog.copy(sets = updatedSets)
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                                            ) { Text("+", modifier = Modifier.semantics { contentDescription = "Increase reps for ${currentLog.exerciseName} set ${st.setNumber}" }) }
                                        }

                                        // Weight kg stepper
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            CairnSecondaryButton(
                                                onClick = {
                                                    val updatedSets = currentLog.sets.toMutableList()
                                                    updatedSets[setIdx] = st.copy(weightKg = max(0.0, st.weightKg - 2.5))
                                                    exerciseLogs[safeIdx] = currentLog.copy(sets = updatedSets)
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                                modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                                            ) { Text("-2.5") }
                                            Text(
                                                text = "${st.weightKg.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }}kg",
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = CairnMonoFamily,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.text2
                                            )
                                            CairnSecondaryButton(
                                                onClick = {
                                                    val updatedSets = currentLog.sets.toMutableList()
                                                    updatedSets[setIdx] = st.copy(weightKg = st.weightKg + 2.5)
                                                    exerciseLogs[safeIdx] = currentLog.copy(sets = updatedSets)
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                                modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                                            ) { Text("+2.5") }
                                        }
                                    }

                                    // Row 3: Quick per-set RPE chips with readable effort guidance
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("RPE:", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                        listOf(
                                            6.0 to "6 (4+ left)",
                                            7.0 to "7 (3 left)",
                                            8.0 to "8 (2 left)",
                                            9.0 to "9 (1 left)",
                                            10.0 to "10 (Max)"
                                        ).forEach { (r, labelStr) ->
                                            CairnSelectChip(
                                                label = labelStr,
                                                selected = st.rpe == r,
                                                onClick = {
                                                    val updatedSets = currentLog.sets.toMutableList()
                                                    updatedSets[setIdx] = st.copy(rpe = r)
                                                    exerciseLogs[safeIdx] = currentLog.copy(sets = updatedSets)
                                                },
                                                isEmberHighlight = true
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnSecondaryButton(
                                onClick = {
                                    val lastSet = currentLog.sets.lastOrNull()
                                    val nextSet = WorkoutSet(
                                        setNumber = currentLog.sets.size + 1,
                                        reps = lastSet?.reps ?: 10,
                                        weightKg = lastSet?.weightKg ?: 0.0,
                                        isCompleted = false
                                    )
                                    exerciseLogs[safeIdx] = currentLog.copy(sets = currentLog.sets + nextSet)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("+ Add Set", style = MaterialTheme.typography.labelSmall) }
                            Spacer(Modifier.weight(1f))
                            if (safeIdx > 0) {
                                CairnSecondaryButton(
                                    onClick = { selectedExIdx = safeIdx - 1 },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("< Prev", style = MaterialTheme.typography.labelSmall) }
                            }
                            if (safeIdx < exerciseLogs.lastIndex) {
                                CairnSecondaryButton(
                                    onClick = { selectedExIdx = safeIdx + 1 },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Next >", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }

                val rpeStep = ((overallRpe * 2f).roundToInt() / 2.0).coerceIn(5.0, 10.0)
                val rpeGuide = WorkoutScienceEngine.getRpeAutoregulationGuidance(rpeStep)
                CairnSunkenBox {
                    Text(
                        "Session Effort: RPE $rpeStep (${rpeGuide.rirLabel})",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    CairnSlider(
                        value = overallRpe,
                        onValueChange = { overallRpe = it },
                        valueRange = 5f..10f,
                        steps = 9
                    )
                    Text(rpeGuide.guidance, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Workout Notes / PR feeling") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = { showFinishConfirm = true },
                        modifier = Modifier.weight(1f)
                    ) { Text("Finish & Review") }
                }
            }
        }
    }

    if (showFinishConfirm) {
        val rpeStep = ((overallRpe * 2f).roundToInt() / 2.0).coerceIn(5.0, 10.0)
        val preview = remember(exerciseLogs.toList()) {
            CrossHubSynergyEngine.evaluateWorkoutPersonalBests(exerciseLibrary, exerciseLogs.toList(), today)
        }
        Dialog(onDismissRequest = { showFinishConfirm = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Session Summary",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${preview.totalReps} completed reps · ${preview.totalVolumeKg.roundToInt()} kg volume · RPE $rpeStep",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = CairnMonoFamily,
                        color = style.text
                    )
                    if (preview.newPrSummaries.isNotEmpty()) {
                        CairnSunkenBox(borderColor = style.ok.copy(alpha = 0.55f)) {
                            Text("New personal records!", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.ok)
                            preview.newPrSummaries.forEach { pr ->
                                Text("• $pr", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                            }
                        }
                    }
                    Text(
                        text = "Saving will auto-update linked Progression Targets, Compounding curves, Time Blocks, and XP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showFinishConfirm = false }, modifier = Modifier.weight(1f)) { Text("Keep Training") }
                        CairnPrimaryButton(
                            onClick = {
                                phase = "complete"
                                val mins = max(5, elapsedTotalSeconds / 60)
                                showFinishConfirm = false
                                onSaveSession(routineName, mins, exerciseLogs.toList(), notes.takeIf { it.isNotBlank() }, rpeStep)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Confirm & Save") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomExerciseDialog(
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        pattern: String,
        primaryMuscle: String,
        equipment: String,
        sets: Int,
        reps: Int,
        formCues: List<String>,
        defaultWeightKg: Double?
    ) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var name by rememberSaveable { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var pattern by rememberSaveable { mutableStateOf("push") }
    var muscle by rememberSaveable { mutableStateOf("Chest & Triceps") }
    var equipment by rememberSaveable { mutableStateOf("Bodyweight") }
    var setsStr by rememberSaveable { mutableStateOf("3") }
    var repsStr by rememberSaveable { mutableStateOf("10") }
    var weightStr by rememberSaveable { mutableStateOf("") }
    var cuesText by rememberSaveable { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Add Custom Exercise",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null && it.isNotBlank()) nameError = null
                    },
                    label = { Text("Exercise Name") },
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("push", "pull", "legs", "core", "cardio", "mobility").forEach { pat ->
                        CairnSelectChip(
                            label = pat.uppercase(),
                            selected = pattern == pat,
                            onClick = { pattern = pat },
                            isEmberHighlight = true
                        )
                    }
                }
                OutlinedTextField(value = muscle, onValueChange = { muscle = it }, label = { Text("Primary Muscle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Equipment") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = setsStr, onValueChange = { setsStr = it.filter(Char::isDigit) }, label = { Text("Sets") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = repsStr, onValueChange = { repsStr = it.filter(Char::isDigit) }, label = { Text("Reps") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = weightStr, onValueChange = { weightStr = it }, label = { Text("Kg (opt)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = cuesText,
                    onValueChange = { cuesText = it },
                    label = { Text("Form Cues (one per line, optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            if (name.isBlank()) {
                                nameError = "Enter an exercise name."
                            } else {
                                val cues = cuesText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                onSave(
                                    name,
                                    pattern,
                                    muscle,
                                    equipment,
                                    setsStr.toIntOrNull() ?: 3,
                                    repsStr.toIntOrNull() ?: 10,
                                    cues,
                                    weightStr.toDoubleOrNull()
                                )
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun EditExerciseCuesDialog(
    exercise: ExerciseItem,
    onDismiss: () -> Unit,
    onSave: (ExerciseItem) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var cuesText by remember { mutableStateOf(exercise.formCues.joinToString("\n")) }
    var weightStr by remember { mutableStateOf(exercise.defaultWeightKg?.toString() ?: "") }
    var setsStr by remember { mutableStateOf(exercise.defaultSets.toString()) }
    var repsStr by remember { mutableStateOf(exercise.defaultReps.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Edit ${exercise.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = setsStr, onValueChange = { setsStr = it.filter(Char::isDigit) }, label = { Text("Default Sets") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = repsStr, onValueChange = { repsStr = it.filter(Char::isDigit) }, label = { Text("Default Reps") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = weightStr, onValueChange = { weightStr = it }, label = { Text("Weight kg") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = cuesText,
                    onValueChange = { cuesText = it },
                    label = { Text("Biomechanical Form Cues (one per line)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            onSave(
                                exercise.copy(
                                    defaultSets = (setsStr.toIntOrNull() ?: exercise.defaultSets).coerceAtLeast(1),
                                    defaultReps = (repsStr.toIntOrNull() ?: exercise.defaultReps).coerceAtLeast(1),
                                    defaultWeightKg = weightStr.toDoubleOrNull(),
                                    formCues = cuesText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutTemplateDialog(
    initial: WorkoutRoutineTemplate? = null,
    exercises: List<ExerciseItem>,
    targets: List<MeasurableTarget> = emptyList(),
    skills: List<NodeItem> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        description: String,
        estimatedMinutes: Int,
        items: List<WorkoutRoutineExercise>,
        linkedTargetId: String?,
        linkedSkillId: String?,
        warmupNotes: String?,
        cooldownNotes: String?
    ) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var desc by rememberSaveable { mutableStateOf(initial?.description ?: "") }
    var minsStr by rememberSaveable { mutableStateOf((initial?.estimatedMinutes ?: 30).toString()) }
    var warmup by rememberSaveable { mutableStateOf(initial?.warmupNotes ?: "") }
    var cooldown by rememberSaveable { mutableStateOf(initial?.cooldownNotes ?: "") }
    var linkedTargetId by rememberSaveable { mutableStateOf(initial?.linkedTargetId) }
    var linkedSkillId by rememberSaveable { mutableStateOf(initial?.linkedSkillId) }
    var formError by remember { mutableStateOf<String?>(null) }
    val selectedIds = remember {
        mutableStateListOf<String>().apply {
            initial?.exercises?.forEach { add(it.exerciseId) }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) "Create Workout Routine" else "Edit Workout Routine",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (formError != null && it.isNotBlank()) formError = null
                    },
                    label = { Text("Routine Name") },
                    isError = formError != null && name.isBlank(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = minsStr, onValueChange = { minsStr = it.filter(Char::isDigit) }, label = { Text("Estimated Minutes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = warmup, onValueChange = { warmup = it }, label = { Text("Warm-up Notes (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = cooldown, onValueChange = { cooldown = it }, label = { Text("Cool-down Notes (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (targets.isNotEmpty()) {
                    Text("Link progression target", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(label = "Auto", selected = linkedTargetId == null, onClick = { linkedTargetId = null })
                        targets.take(5).forEach { t ->
                            CairnSelectChip(
                                label = t.title,
                                selected = linkedTargetId == t.id,
                                onClick = { linkedTargetId = t.id },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                if (skills.isNotEmpty()) {
                    Text("Link skill node", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(label = "None", selected = linkedSkillId == null, onClick = { linkedSkillId = null })
                        skills.take(5).forEach { sk ->
                            CairnSelectChip(
                                label = sk.n,
                                selected = linkedSkillId == sk.id,
                                onClick = { linkedSkillId = sk.id },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                Text("Select Exercises", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                exercises.take(20).forEach { ex ->
                    val checked = ex.id in selectedIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = checked,
                                role = Role.Checkbox,
                                onValueChange = { isChecked ->
                                    if (isChecked) selectedIds.add(ex.id) else selectedIds.remove(ex.id)
                                    if (formError != null && selectedIds.isNotEmpty() && name.isNotBlank()) formError = null
                                }
                            )
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = style.primary,
                                checkmarkColor = style.onPrimary,
                                uncheckedColor = style.text2
                            )
                        )
                        Text("${ex.name} (${ex.pattern})", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                }
                formError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            when {
                                name.isBlank() -> formError = "Enter a routine name."
                                selectedIds.isEmpty() -> formError = "Select at least one exercise."
                                else -> {
                                    val mapped = selectedIds.map { id ->
                                        val existingItem = initial?.exercises?.firstOrNull { it.exerciseId == id }
                                        val ex = exercises.firstOrNull { it.id == id }
                                        existingItem ?: WorkoutRoutineExercise(
                                            exerciseId = id,
                                            sets = ex?.defaultSets ?: 3,
                                            targetReps = ex?.defaultReps ?: 10,
                                            targetWeightKg = ex?.defaultWeightKg
                                        )
                                    }
                                    onSave(
                                        name,
                                        desc,
                                        minsStr.toIntOrNull() ?: 30,
                                        mapped,
                                        linkedTargetId,
                                        linkedSkillId,
                                        warmup.trim().takeIf { it.isNotBlank() },
                                        cooldown.trim().takeIf { it.isNotBlank() }
                                    )
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (initial == null) "Create" else "Save") }
                }
            }
        }
    }
}


private enum class BodyMapViewOrientation(val label: String) {
    FRONT("Front"),
    BACK("Back"),
    BOTH("Both")
}

private enum class MuscleGroupKey(
    val key: String,
    val displayName: String,
    val pattern: String,
    val desc: String,
    val targets: String
) {
    CHEST(
        key = "chest",
        displayName = "Pectoralis Major & Minor",
        pattern = "push",
        desc = "Clavicular & sternal chest plates for pressing and dips.",
        targets = "Standard Push-ups, Dips, Ring Flies"
    ),
    SHOULDERS(
        key = "shoulders",
        displayName = "Anterior & Lateral Deltoids",
        pattern = "push",
        desc = "Overhead pressing and scapular stabilization.",
        targets = "Pike Push-ups, Handstand Holds, Planche Leans"
    ),
    BICEPS(
        key = "biceps",
        displayName = "Biceps Brachii & Brachialis",
        pattern = "pull",
        desc = "Elbow flexors and forearm supination drivers for vertical pulling.",
        targets = "Chin-ups, Commando Pull-ups, Inverted Rows"
    ),
    TRICEPS(
        key = "triceps",
        displayName = "Triceps (3 Heads)",
        pattern = "push",
        desc = "Lateral, long, and medial heads for lockouts and dips.",
        targets = "Diamond Push-ups, Dips, Tiger Bend Push-ups"
    ),
    ABS(
        key = "abs",
        displayName = "Rectus Abdominis & Obliques",
        pattern = "core",
        desc = "Anterior core bracing and anti-extension trunk stability.",
        targets = "Hanging Leg Raises, Hollow Body, L-Sit"
    ),
    LATS(
        key = "lats",
        displayName = "Latissimus Dorsi",
        pattern = "pull",
        desc = "Primary vertical and horizontal pulling musculature.",
        targets = "Wide-Grip Pull-ups, Archer Pull-ups, Front Lever"
    ),
    BACK(
        key = "back",
        displayName = "Trapezius & Rhomboids",
        pattern = "pull",
        desc = "Upper and mid-back scaffolding for posture and scapular retraction.",
        targets = "Face Pulls, Australian Rows, Scapular Pulls"
    ),
    GLUTES(
        key = "glutes",
        displayName = "Gluteus Maximus & Medius",
        pattern = "legs",
        desc = "Posterior chain hip extension and pelvic stability.",
        targets = "Deep Squats, Bulgarian Split Squats, Glute Bridges"
    ),
    QUADS(
        key = "quads",
        displayName = "Quadriceps",
        pattern = "legs",
        desc = "Knee extensors driving squat mechanics and deceleration.",
        targets = "Pistol Squats, Sissy Squats, Step-ups"
    ),
    HAMSTRINGS(
        key = "hamstrings",
        displayName = "Hamstrings Complex",
        pattern = "legs",
        desc = "Posterior knee flexion and hip hinge control.",
        targets = "Nordic Curls, Single-Leg Romanian Deadlifts"
    ),
    CALVES(
        key = "calves",
        displayName = "Gastrocnemius & Soleus",
        pattern = "legs",
        desc = "Ankle plantarflexion and elastic gait stability.",
        targets = "Single-Leg Calf Raises, Jump Rope, Box Hops"
    )
}

private data class MuscleVolumeSummary(
    val sets: Int = 0,
    val exercises: List<String> = emptyList()
)

private fun compute7DayMuscleVolume(
    sessions: List<WorkoutSessionRecord>,
    nowMs: Long = System.currentTimeMillis()
): Map<MuscleGroupKey, MuscleVolumeSummary> {
    val oneWeekAgo = nowMs - 7L * 24L * 60L * 60L * 1000L
    val recent = sessions.filter { it.timestamp >= oneWeekAgo }
    val setsMap = MuscleGroupKey.entries.associateWith { 0 }.toMutableMap()
    val exMap = MuscleGroupKey.entries.associateWith { linkedSetOf<String>() }.toMutableMap()

    fun addVolume(muscle: MuscleGroupKey, deltaSets: Int, exName: String) {
        setsMap[muscle] = (setsMap[muscle] ?: 0) + deltaSets
        exMap[muscle]?.add(exName)
    }

    recent.forEach { session ->
        session.exercises.forEach { exLog ->
            val completedSets = exLog.sets.count { it.isCompleted }
            if (completedSets <= 0) return@forEach
            val lower = exLog.exerciseName.lowercase()
            val pat = exLog.pattern.lowercase()
            when {
                pat == "push" || "push" in lower || "dip" in lower || "press" in lower || "chest" in lower -> {
                    addVolume(MuscleGroupKey.CHEST, completedSets, exLog.exerciseName)
                    addVolume(MuscleGroupKey.SHOULDERS, ceil(completedSets * 0.7).toInt(), exLog.exerciseName)
                    addVolume(MuscleGroupKey.TRICEPS, ceil(completedSets * 0.8).toInt(), exLog.exerciseName)
                }
                pat == "pull" || "pull" in lower || "chin" in lower || "row" in lower -> {
                    addVolume(MuscleGroupKey.LATS, completedSets, exLog.exerciseName)
                    addVolume(MuscleGroupKey.BACK, ceil(completedSets * 0.8).toInt(), exLog.exerciseName)
                    addVolume(MuscleGroupKey.BICEPS, ceil(completedSets * 0.7).toInt(), exLog.exerciseName)
                }
                pat == "legs" || "squat" in lower || "lunge" in lower || "jump" in lower -> {
                    addVolume(MuscleGroupKey.QUADS, completedSets, exLog.exerciseName)
                    addVolume(MuscleGroupKey.GLUTES, ceil(completedSets * 0.8).toInt(), exLog.exerciseName)
                    addVolume(MuscleGroupKey.HAMSTRINGS, ceil(completedSets * 0.7).toInt(), exLog.exerciseName)
                    addVolume(MuscleGroupKey.CALVES, ceil(completedSets * 0.5).toInt(), exLog.exerciseName)
                }
                pat == "core" || "plank" in lower || "hollow" in lower || "crunch" in lower || "leg raise" in lower -> {
                    addVolume(MuscleGroupKey.ABS, completedSets, exLog.exerciseName)
                }
                else -> {
                    addVolume(MuscleGroupKey.ABS, ceil(completedSets * 0.5).toInt(), exLog.exerciseName)
                }
            }
        }
    }

    return MuscleGroupKey.entries.associateWith { m ->
        MuscleVolumeSummary(
            sets = setsMap[m] ?: 0,
            exercises = exMap[m]?.toList().orEmpty()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveCalisthenicsBodyMapSection(
    sessions: List<WorkoutSessionRecord>,
    balanceReport: com.selfcarehero.nativeapp.domain.WeeklyMuscleBalanceReport,
    onFilterRoutineByPattern: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    var orientation by rememberSaveable { mutableStateOf(BodyMapViewOrientation.BOTH) }
    var selectedMuscle by rememberSaveable { mutableStateOf<MuscleGroupKey?>(MuscleGroupKey.CHEST) }

    val volumeMap = remember(sessions) { compute7DayMuscleVolume(sessions) }

    fun toggleMuscle(target: MuscleGroupKey) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedMuscle = if (selectedMuscle == target) null else target
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Header + Orientation Switcher matching BodyMuscleHeatmap.tsx
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .background(style.surfaceSunken)
                        .border(1.dp, style.line, RoundedCornerShape(style.controlCorner)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CairnIcons.Activity,
                        contentDescription = null,
                        tint = style.emberText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Muscle Stimulus Map",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        CairnTagBadge(text = "7-Day Volume")
                    }
                    Text(
                        text = "Tracks how many hard sets each muscle group got over the last 7 days",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }
        }

        CairnSegmentBar(
            items = listOf(
                BodyMapViewOrientation.FRONT to BodyMapViewOrientation.FRONT.label,
                BodyMapViewOrientation.BACK to BodyMapViewOrientation.BACK.label,
                BodyMapViewOrientation.BOTH to BodyMapViewOrientation.BOTH.label
            ),
            selectedValue = orientation,
            onSelect = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                orientation = it
            }
        )

        // WHO Strength Coverage + Push : Pull Balance Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSunkenBox(
                modifier = Modifier.weight(1f),
                borderColor = if (balanceReport.meetsWhoStrengthGuideline) style.ok.copy(alpha = 0.4f) else style.line
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = CairnIcons.CheckCircle2,
                        contentDescription = null,
                        tint = if (balanceReport.meetsWhoStrengthGuideline) style.ok else style.text2,
                        modifier = Modifier.size(15.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "WHO Strength Coverage",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = balanceReport.whoSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }
            CairnSunkenBox(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = CairnIcons.Dumbbell,
                        contentDescription = null,
                        tint = style.emberText,
                        modifier = Modifier.size(15.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Push : Pull Ratio",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        val ratioStr = balanceReport.pushPullRatio?.let { "${balanceReport.pushSets}:${balanceReport.pullSets} (${it}:1) · " } ?: ""
                        Text(
                            text = "$ratioStr${balanceReport.pushPullGuidance}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }
        }

        // Ember Intensity Legend
        CairnSunkenBox(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HeatmapLegendSwatch(color = style.heatColor(0), border = style.lineStrong, label = "Fresh (0)", textColor = style.text2)
                HeatmapLegendSwatch(color = style.heatColor(1), border = style.line, label = "Light (1–3)", textColor = style.text2)
                HeatmapLegendSwatch(color = style.heatColor(2), border = style.line, label = "Building (4–7)", textColor = style.text2)
                HeatmapLegendSwatch(color = style.heatColor(3), border = style.line, label = "Optimal (8+)", textColor = style.text2)
                HeatmapLegendSwatch(color = style.ember, border = style.text, label = "Selected", textColor = style.emberText)
            }
        }

        // Accessible 48dp Muscle Selector Chips (all 11 muscle groups with 7d sets)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MuscleGroupKey.entries.forEach { muscle ->
                val sets = volumeMap[muscle]?.sets ?: 0
                val isSelected = selectedMuscle == muscle
                CairnSelectChip(
                    label = "${muscle.key.replaceFirstChar { it.uppercase() }} $sets",
                    selected = isSelected,
                    onClick = { toggleMuscle(muscle) },
                    isEmberHighlight = true
                )
            }
        }

        // Interactive Anterior (Front) & Posterior (Back) Canvas Diagrams
        CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top
            ) {
                if (orientation == BodyMapViewOrientation.FRONT || orientation == BodyMapViewOrientation.BOTH) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = if (orientation == BodyMapViewOrientation.BOTH) Modifier.weight(1f) else Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Anterior (front)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        Spacer(Modifier.height(6.dp))
                        AnatomicalBodyCanvas(
                            isAnterior = true,
                            volumeMap = volumeMap,
                            selectedMuscle = selectedMuscle,
                            onTapMuscle = ::toggleMuscle,
                            modifier = Modifier
                                .widthIn(max = 200.dp)
                                .fillMaxWidth()
                                .aspectRatio(220f / 380f)
                        )
                    }
                }
                if (orientation == BodyMapViewOrientation.BACK || orientation == BodyMapViewOrientation.BOTH) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = if (orientation == BodyMapViewOrientation.BOTH) Modifier.weight(1f) else Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Posterior (back)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        Spacer(Modifier.height(6.dp))
                        AnatomicalBodyCanvas(
                            isAnterior = false,
                            volumeMap = volumeMap,
                            selectedMuscle = selectedMuscle,
                            onTapMuscle = ::toggleMuscle,
                            modifier = Modifier
                                .widthIn(max = 200.dp)
                                .fillMaxWidth()
                                .aspectRatio(220f / 380f)
                        )
                    }
                }
            }
        }

        // Interactive Selected-Muscle Inspection Card
        val currentMuscle = selectedMuscle
        if (currentMuscle != null) {
            val summary = volumeMap[currentMuscle] ?: MuscleVolumeSummary()
            CairnSunkenBox(borderColor = style.lineStrong, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(style.ember)
                        )
                        Text(
                            text = currentMuscle.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    CairnTagBadge(
                        text = "${summary.sets} Sets This Week",
                        isEmber = true
                    )
                }

                Text(
                    text = currentMuscle.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                HorizontalDivider(color = style.line)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Calisthenics Drivers",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        Text(
                            text = currentMuscle.targets,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = style.ok
                        )
                    }
                    CairnPrimaryButton(
                        onClick = { onFilterRoutineByPattern(currentMuscle.pattern) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Filter Routine", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.width(4.dp))
                        Icon(CairnIcons.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }

                if (summary.exercises.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(CairnIcons.CheckCircle2, contentDescription = null, tint = style.ok, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Logged: ${summary.exercises.take(3).joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }
        } else {
            CairnSunkenBox {
                Text(
                    text = "Tap any muscle group above or on the diagram to inspect weekly sets and calisthenics exercises.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }
    }
}

@Composable
private fun HeatmapLegendSwatch(
    color: Color,
    border: Color,
    label: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
                .border(1.dp, border, RoundedCornerShape(3.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = CairnMonoFamily,
            color = textColor
        )
    }
}

@Composable
private fun AnatomicalBodyCanvas(
    isAnterior: Boolean,
    volumeMap: Map<MuscleGroupKey, MuscleVolumeSummary>,
    selectedMuscle: MuscleGroupKey?,
    onTapMuscle: (MuscleGroupKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val sharedPath = remember { Path() }

    fun muscleFill(key: MuscleGroupKey): Color {
        if (selectedMuscle == key) return style.ember
        val sets = volumeMap[key]?.sets ?: 0
        return when {
            sets == 0 -> style.heatColor(0)
            sets < 4 -> style.heatColor(1)
            sets < 8 -> style.heatColor(2)
            else -> style.heatColor(3)
        }
    }

    fun muscleStroke(key: MuscleGroupKey): Color {
        if (selectedMuscle == key) return style.text
        val sets = volumeMap[key]?.sets ?: 0
        return if (sets == 0) style.lineStrong else style.emberText
    }

    Canvas(
        modifier = modifier
            .pointerInput(isAnterior) {
                detectTapGestures { offset ->
                    val lx = (offset.x / size.width.coerceAtLeast(1)) * 220f
                    val ly = (offset.y / size.height.coerceAtLeast(1)) * 380f
                    val hit = if (isAnterior) hitTestAnterior(lx, ly) else hitTestPosterior(lx, ly)
                    if (hit != null) onTapMuscle(hit)
                }
            }
            .semantics {
                contentDescription = if (isAnterior) {
                    "Anterior interactive muscle stimulus diagram"
                } else {
                    "Posterior interactive muscle stimulus diagram"
                }
            }
    ) {
        val sx = size.width / 220f
        val sy = size.height / 380f
        val baseStroke = Stroke(width = 1.25f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = 0.9f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun DrawScope.fillAndStroke(fillColor: Color, strokeColor: Color, build: Path.(Float, Float) -> Unit) {
            sharedPath.reset()
            sharedPath.build(sx, sy)
            drawPath(sharedPath, color = fillColor, style = Fill)
            drawPath(sharedPath, color = strokeColor, style = baseStroke)
        }

        if (isAnterior) {
            // Head & Neck & Clavicles
            fillAndStroke(style.surface, style.lineStrong) { w, h ->
                moveTo(110f * w, 16f * h)
                cubicTo(96f * w, 16f * h, 92f * w, 28f * h, 94f * w, 42f * h)
                cubicTo(95f * w, 50f * h, 102f * w, 58f * h, 110f * w, 60f * h)
                cubicTo(118f * w, 58f * h, 125f * w, 50f * h, 126f * w, 42f * h)
                cubicTo(128f * w, 28f * h, 124f * w, 16f * h, 110f * w, 16f * h)
                close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(102f * w, 55f * h); lineTo(100f * w, 70f * h); lineTo(120f * w, 70f * h); lineTo(118f * w, 55f * h); close()
            }
            sharedPath.reset()
            sharedPath.moveTo(109f * sx, 70f * sy); sharedPath.cubicTo(95f * sx, 68f * sy, 76f * sx, 64f * sy, 66f * sx, 73f * sy)
            sharedPath.moveTo(111f * sx, 70f * sy); sharedPath.cubicTo(125f * sx, 68f * sy, 144f * sx, 64f * sy, 154f * sx, 73f * sy)
            drawPath(sharedPath, color = style.lineStrong, style = thinStroke)

            // Shoulders
            val shFill = muscleFill(MuscleGroupKey.SHOULDERS)
            val shStroke = muscleStroke(MuscleGroupKey.SHOULDERS)
            fillAndStroke(shFill, shStroke) { w, h ->
                moveTo(66f * w, 73f * h)
                cubicTo(52f * w, 75f * h, 41f * w, 86f * h, 39f * w, 100f * h)
                cubicTo(38f * w, 111f * h, 44f * w, 120f * h, 52f * w, 124f * h)
                cubicTo(56f * w, 116f * h, 61f * w, 98f * h, 67f * w, 82f * h)
                close()
            }
            fillAndStroke(shFill, shStroke) { w, h ->
                moveTo(154f * w, 73f * h)
                cubicTo(168f * w, 75f * h, 179f * w, 86f * h, 181f * w, 100f * h)
                cubicTo(182f * w, 111f * h, 176f * w, 120f * h, 168f * w, 124f * h)
                cubicTo(164f * w, 116f * h, 159f * w, 98f * h, 153f * w, 82f * h)
                close()
            }

            // Chest
            val chFill = muscleFill(MuscleGroupKey.CHEST)
            val chStroke = muscleStroke(MuscleGroupKey.CHEST)
            fillAndStroke(chFill, chStroke) { w, h ->
                moveTo(67f * w, 75f * h)
                cubicTo(84f * w, 72f * h, 107f * w, 72f * h, 108f * w, 76f * h)
                cubicTo(109f * w, 94f * h, 108f * w, 112f * h, 106f * w, 116f * h)
                cubicTo(94f * w, 118f * h, 74f * w, 117f * h, 63f * w, 103f * h)
                cubicTo(61f * w, 92f * h, 63f * w, 83f * h, 67f * w, 75f * h)
                close()
            }
            fillAndStroke(chFill, chStroke) { w, h ->
                moveTo(153f * w, 75f * h)
                cubicTo(136f * w, 72f * h, 113f * w, 72f * h, 112f * w, 76f * h)
                cubicTo(111f * w, 94f * h, 112f * w, 112f * h, 114f * w, 116f * h)
                cubicTo(126f * w, 118f * h, 146f * w, 117f * h, 157f * w, 103f * h)
                cubicTo(159f * w, 92f * h, 157f * w, 83f * h, 153f * w, 75f * h)
                close()
            }
            drawLine(style.bg, Offset(110f * sx, 73f * sy), Offset(110f * sx, 117f * sy), strokeWidth = 1.5f * sx)

            // Biceps
            val biFill = muscleFill(MuscleGroupKey.BICEPS)
            val biStroke = muscleStroke(MuscleGroupKey.BICEPS)
            fillAndStroke(biFill, biStroke) { w, h ->
                moveTo(45f * w, 112f * h)
                cubicTo(40f * w, 125f * h, 41f * w, 142f * h, 47f * w, 155f * h)
                cubicTo(54f * w, 151f * h, 58f * w, 139f * h, 56f * w, 121f * h)
                cubicTo(55f * w, 116f * h, 50f * w, 113f * h, 45f * w, 112f * h)
                close()
            }
            fillAndStroke(biFill, biStroke) { w, h ->
                moveTo(175f * w, 112f * h)
                cubicTo(180f * w, 125f * h, 179f * w, 142f * h, 173f * w, 155f * h)
                cubicTo(166f * w, 151f * h, 162f * w, 139f * h, 164f * w, 121f * h)
                cubicTo(165f * w, 116f * h, 170f * w, 113f * h, 175f * w, 112f * h)
                close()
            }

            // Forearms & Hands
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(46f * w, 156f * h); cubicTo(37f * w, 174f * h, 37f * w, 199f * h, 43f * w, 213f * h); cubicTo(48f * w, 213f * h, 53f * w, 195f * h, 54f * w, 171f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(174f * w, 156f * h); cubicTo(183f * w, 174f * h, 183f * w, 199f * h, 177f * w, 213f * h); cubicTo(172f * w, 213f * h, 167f * w, 195f * h, 166f * w, 171f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(42f * w, 214f * h); lineTo(37f * w, 230f * h); lineTo(46f * w, 230f * h); lineTo(47f * w, 215f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(178f * w, 214f * h); lineTo(183f * w, 230f * h); lineTo(174f * w, 230f * h); lineTo(173f * w, 215f * h); close()
            }

            // Abs (3 paired rectus segments + oblique contour)
            val abFill = muscleFill(MuscleGroupKey.ABS)
            val abStroke = muscleStroke(MuscleGroupKey.ABS)
            val absBands = listOf(
                Triple(89f to 118f, 107f to 133f, 89f to 130f),
                Triple(88f to 135f, 107f to 152f, 88f to 148f),
                Triple(90f to 154f, 106f to 172f, 92f to 169f)
            )
            absBands.forEach { (tl, br, _) ->
                drawRoundRect(
                    color = abFill,
                    topLeft = Offset(tl.first * sx, tl.second * sy),
                    size = Size((br.first - tl.first) * sx, (br.second - tl.second) * sy),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * sx, 3f * sy)
                )
                drawRoundRect(
                    color = abStroke,
                    topLeft = Offset(tl.first * sx, tl.second * sy),
                    size = Size((br.first - tl.first) * sx, (br.second - tl.second) * sy),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * sx, 3f * sy),
                    style = thinStroke
                )
                val rxStart = 220f - br.first
                val rxEnd = 220f - tl.first
                drawRoundRect(
                    color = abFill,
                    topLeft = Offset(rxStart * sx, tl.second * sy),
                    size = Size((rxEnd - rxStart) * sx, (br.second - tl.second) * sy),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * sx, 3f * sy)
                )
                drawRoundRect(
                    color = abStroke,
                    topLeft = Offset(rxStart * sx, tl.second * sy),
                    size = Size((rxEnd - rxStart) * sx, (br.second - tl.second) * sy),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * sx, 3f * sy),
                    style = thinStroke
                )
            }
            sharedPath.reset()
            sharedPath.moveTo(76f * sx, 146f * sy); sharedPath.cubicTo(81f * sx, 163f * sy, 91f * sx, 180f * sy, 104f * sx, 186f * sy)
            sharedPath.moveTo(144f * sx, 146f * sy); sharedPath.cubicTo(139f * sx, 163f * sy, 129f * sx, 180f * sy, 116f * sx, 186f * sy)
            drawPath(sharedPath, color = abStroke, style = baseStroke)

            // Pelvis
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(85f * w, 186f * h); cubicTo(100f * w, 190f * h, 120f * w, 190f * h, 135f * w, 186f * h)
                lineTo(134f * w, 200f * h); cubicTo(114f * w, 206f * h, 106f * w, 206f * h, 86f * w, 200f * h); close()
            }

            // Quads
            val qFill = muscleFill(MuscleGroupKey.QUADS)
            val qStroke = muscleStroke(MuscleGroupKey.QUADS)
            fillAndStroke(qFill, qStroke) { w, h ->
                moveTo(82f * w, 200f * h)
                cubicTo(69f * w, 220f * h, 67f * w, 250f * h, 77f * w, 274f * h)
                cubicTo(84f * w, 278f * h, 92f * w, 278f * h, 98f * w, 274f * h)
                cubicTo(106f * w, 244f * h, 106f * w, 220f * h, 102f * w, 202f * h)
                close()
            }
            fillAndStroke(qFill, qStroke) { w, h ->
                moveTo(138f * w, 200f * h)
                cubicTo(151f * w, 220f * h, 153f * w, 250f * h, 143f * w, 274f * h)
                cubicTo(136f * w, 278f * h, 128f * w, 278f * h, 122f * w, 274f * h)
                cubicTo(114f * w, 244f * h, 114f * w, 220f * h, 118f * w, 202f * h)
                close()
            }

            // Knees
            drawOval(style.surface, topLeft = Offset(82.5f * sx, 277.5f * sy), size = Size(11f * sx, 13f * sy))
            drawOval(style.line, topLeft = Offset(82.5f * sx, 277.5f * sy), size = Size(11f * sx, 13f * sy), style = thinStroke)
            drawOval(style.surface, topLeft = Offset(126.5f * sx, 277.5f * sy), size = Size(11f * sx, 13f * sy))
            drawOval(style.line, topLeft = Offset(126.5f * sx, 277.5f * sy), size = Size(11f * sx, 13f * sy), style = thinStroke)

            // Calves
            val cFill = muscleFill(MuscleGroupKey.CALVES)
            val cStroke = muscleStroke(MuscleGroupKey.CALVES)
            fillAndStroke(cFill, cStroke) { w, h ->
                moveTo(83f * w, 294f * h); cubicTo(73f * w, 313f * h, 74f * w, 338f * h, 83f * w, 358f * h)
                cubicTo(89f * w, 358f * h, 95f * w, 342f * h, 94f * w, 320f * h); cubicTo(93f * w, 303f * h, 92f * w, 295f * h, 91f * w, 294f * h); close()
            }
            fillAndStroke(cFill, cStroke) { w, h ->
                moveTo(137f * w, 294f * h); cubicTo(147f * w, 313f * h, 146f * w, 338f * h, 137f * w, 358f * h)
                cubicTo(131f * w, 358f * h, 125f * w, 342f * h, 126f * w, 320f * h); cubicTo(127f * w, 303f * h, 128f * w, 295f * h, 129f * w, 294f * h); close()
            }

            // Feet
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(78f * w, 359f * h); lineTo(70f * w, 372f * h); lineTo(91f * w, 372f * h); lineTo(88f * w, 359f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(142f * w, 359f * h); lineTo(150f * w, 372f * h); lineTo(129f * w, 372f * h); lineTo(132f * w, 359f * h); close()
            }
        } else {
            // Posterior Head & Neck
            fillAndStroke(style.surface, style.lineStrong) { w, h ->
                moveTo(110f * w, 16f * h)
                cubicTo(96f * w, 16f * h, 92f * w, 28f * h, 94f * w, 42f * h)
                cubicTo(95f * w, 50f * h, 102f * w, 58f * h, 110f * w, 60f * h)
                cubicTo(118f * w, 58f * h, 125f * w, 50f * h, 126f * w, 42f * h)
                cubicTo(128f * w, 28f * h, 124f * w, 16f * h, 110f * w, 16f * h)
                close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(104f * w, 53f * h); lineTo(102f * w, 67f * h); lineTo(118f * w, 67f * h); lineTo(116f * w, 53f * h); close()
            }

            // Upper Back (Traps & Rhomboids)
            fillAndStroke(muscleFill(MuscleGroupKey.BACK), muscleStroke(MuscleGroupKey.BACK)) { w, h ->
                moveTo(103f * w, 54f * h)
                cubicTo(107f * w, 51f * h, 113f * w, 51f * h, 117f * w, 54f * h)
                lineTo(145f * w, 72f * h)
                cubicTo(133f * w, 83f * h, 117f * w, 104f * h, 110f * w, 115f * h)
                cubicTo(103f * w, 104f * h, 87f * w, 83f * h, 75f * w, 72f * h)
                close()
            }

            // Rear Delts
            val rdFill = muscleFill(MuscleGroupKey.SHOULDERS)
            val rdStroke = muscleStroke(MuscleGroupKey.SHOULDERS)
            fillAndStroke(rdFill, rdStroke) { w, h ->
                moveTo(74f * w, 72f * h); cubicTo(59f * w, 76f * h, 43f * w, 88f * h, 41f * w, 101f * h)
                cubicTo(44f * w, 110f * h, 52f * w, 116f * h, 57f * w, 118f * h); cubicTo(62f * w, 105f * h, 68f * w, 89f * h, 74f * w, 76f * h); close()
            }
            fillAndStroke(rdFill, rdStroke) { w, h ->
                moveTo(146f * w, 72f * h); cubicTo(161f * w, 76f * h, 177f * w, 88f * h, 179f * w, 101f * h)
                cubicTo(176f * w, 110f * h, 168f * w, 116f * h, 163f * w, 118f * h); cubicTo(158f * w, 105f * h, 152f * w, 89f * h, 146f * w, 76f * h); close()
            }

            // Lats
            val latFill = muscleFill(MuscleGroupKey.LATS)
            val latStroke = muscleStroke(MuscleGroupKey.LATS)
            fillAndStroke(latFill, latStroke) { w, h ->
                moveTo(71f * w, 85f * h); cubicTo(57f * w, 108f * h, 61f * w, 137f * h, 75f * w, 161f * h)
                cubicTo(88f * w, 161f * h, 98f * w, 153f * h, 106f * w, 143f * h); cubicTo(104f * w, 122f * h, 92f * w, 98f * h, 77f * w, 85f * h); close()
            }
            fillAndStroke(latFill, latStroke) { w, h ->
                moveTo(149f * w, 85f * h); cubicTo(163f * w, 108f * h, 159f * w, 137f * h, 145f * w, 161f * h)
                cubicTo(132f * w, 161f * h, 122f * w, 153f * h, 114f * w, 143f * h); cubicTo(116f * w, 122f * h, 128f * w, 98f * h, 143f * w, 85f * h); close()
            }
            drawLine(style.bg, Offset(110f * sx, 67f * sy), Offset(110f * sx, 183f * sy), strokeWidth = 1.5f * sx)

            // Triceps
            val triFill = muscleFill(MuscleGroupKey.TRICEPS)
            val triStroke = muscleStroke(MuscleGroupKey.TRICEPS)
            fillAndStroke(triFill, triStroke) { w, h ->
                moveTo(43f * w, 106f * h); cubicTo(38f * w, 122f * h, 41f * w, 144f * h, 47f * w, 156f * h)
                cubicTo(53f * w, 154f * h, 57f * w, 142f * h, 57f * w, 122f * h); close()
            }
            fillAndStroke(triFill, triStroke) { w, h ->
                moveTo(177f * w, 106f * h); cubicTo(182f * w, 122f * h, 179f * w, 144f * h, 173f * w, 156f * h)
                cubicTo(167f * w, 154f * h, 163f * w, 142f * h, 163f * w, 122f * h); close()
            }

            // Forearms & Lower Back
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(47f * w, 158f * h); cubicTo(38f * w, 176f * h, 38f * w, 200f * h, 44f * w, 214f * h); cubicTo(48f * w, 214f * h, 53f * w, 196f * h, 54f * w, 172f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(173f * w, 158f * h); cubicTo(182f * w, 176f * h, 182f * w, 200f * h, 176f * w, 214f * h); cubicTo(172f * w, 214f * h, 167f * w, 196f * h, 166f * w, 172f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(97f * w, 161f * h); lineTo(123f * w, 161f * h); lineTo(121f * w, 185f * h); lineTo(99f * w, 185f * h); close()
            }

            // Glutes
            val glFill = muscleFill(MuscleGroupKey.GLUTES)
            val glStroke = muscleStroke(MuscleGroupKey.GLUTES)
            fillAndStroke(glFill, glStroke) { w, h ->
                moveTo(76f * w, 186f * h); cubicTo(68f * w, 202f * h, 71f * w, 226f * h, 91f * w, 233f * h)
                cubicTo(104f * w, 235f * h, 108f * w, 227f * h, 109f * w, 190f * h); close()
            }
            fillAndStroke(glFill, glStroke) { w, h ->
                moveTo(144f * w, 186f * h); cubicTo(152f * w, 202f * h, 149f * w, 226f * h, 129f * w, 233f * h)
                cubicTo(116f * w, 235f * h, 112f * w, 227f * h, 111f * w, 190f * h); close()
            }
            drawLine(style.bg, Offset(110f * sx, 188f * sy), Offset(110f * sx, 234f * sy), strokeWidth = 1.5f * sx)

            // Hamstrings
            val hmFill = muscleFill(MuscleGroupKey.HAMSTRINGS)
            val hmStroke = muscleStroke(MuscleGroupKey.HAMSTRINGS)
            fillAndStroke(hmFill, hmStroke) { w, h ->
                moveTo(82f * w, 235f * h); cubicTo(73f * w, 251f * h, 75f * w, 271f * h, 83f * w, 283f * h)
                cubicTo(91f * w, 285f * h, 97f * w, 281f * h, 103f * w, 275f * h); cubicTo(104f * w, 257f * h, 102f * w, 243f * h, 98f * w, 235f * h); close()
            }
            fillAndStroke(hmFill, hmStroke) { w, h ->
                moveTo(138f * w, 235f * h); cubicTo(147f * w, 251f * h, 145f * w, 271f * h, 137f * w, 283f * h)
                cubicTo(129f * w, 285f * h, 123f * w, 281f * h, 117f * w, 275f * h); cubicTo(116f * w, 257f * h, 118f * w, 243f * h, 122f * w, 235f * h); close()
            }

            // Posterior Calves
            val pcFill = muscleFill(MuscleGroupKey.CALVES)
            val pcStroke = muscleStroke(MuscleGroupKey.CALVES)
            fillAndStroke(pcFill, pcStroke) { w, h ->
                moveTo(82f * w, 292f * h); cubicTo(72f * w, 310f * h, 74f * w, 334f * h, 83f * w, 356f * h)
                cubicTo(89f * w, 356f * h, 96f * w, 338f * h, 96f * w, 318f * h); cubicTo(96f * w, 304f * h, 94f * w, 294f * h, 92f * w, 292f * h); close()
            }
            fillAndStroke(pcFill, pcStroke) { w, h ->
                moveTo(138f * w, 292f * h); cubicTo(148f * w, 310f * h, 146f * w, 334f * h, 137f * w, 356f * h)
                cubicTo(131f * w, 356f * h, 124f * w, 338f * h, 124f * w, 318f * h); cubicTo(124f * w, 304f * h, 126f * w, 294f * h, 128f * w, 292f * h); close()
            }

            // Feet
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(81f * w, 358f * h); lineTo(72f * w, 372f * h); lineTo(92f * w, 372f * h); lineTo(91f * w, 358f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(139f * w, 358f * h); lineTo(148f * w, 372f * h); lineTo(128f * w, 372f * h); lineTo(129f * w, 358f * h); close()
            }
        }
    }
}

private fun hitTestAnterior(x: Float, y: Float): MuscleGroupKey? = when {
    y in 72f..125f && (x in 36f..64f || x in 156f..184f) -> MuscleGroupKey.SHOULDERS
    y in 72f..118f && x in 63f..157f -> MuscleGroupKey.CHEST
    y in 112f..158f && (x in 38f..60f || x in 160f..182f) -> MuscleGroupKey.BICEPS
    y in 118f..186f && x in 76f..144f -> MuscleGroupKey.ABS
    y in 200f..278f && (x in 66f..106f || x in 114f..154f) -> MuscleGroupKey.QUADS
    y in 292f..360f && (x in 72f..96f || x in 124f..148f) -> MuscleGroupKey.CALVES
    else -> null
}

private fun hitTestPosterior(x: Float, y: Float): MuscleGroupKey? = when {
    y in 50f..98f && x in 75f..145f -> MuscleGroupKey.BACK
    y in 70f..118f && (x in 38f..74f || x in 146f..182f) -> MuscleGroupKey.SHOULDERS
    y in 84f..162f && (x in 58f..106f || x in 114f..162f) -> MuscleGroupKey.LATS
    y in 105f..158f && (x in 36f..58f || x in 162f..184f) -> MuscleGroupKey.TRICEPS
    y in 185f..235f && (x in 68f..109f || x in 111f..152f) -> MuscleGroupKey.GLUTES
    y in 235f..286f && (x in 72f..104f || x in 116f..148f) -> MuscleGroupKey.HAMSTRINGS
    y in 290f..358f && (x in 70f..98f || x in 122f..150f) -> MuscleGroupKey.CALVES
    else -> null
}
