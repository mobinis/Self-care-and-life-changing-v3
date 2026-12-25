package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EnglishFlagshipCurriculumCatalog
import com.selfcarehero.nativeapp.domain.EnglishLessonSpec
import com.selfcarehero.nativeapp.domain.EnglishPracticeStudioEngine
import com.selfcarehero.nativeapp.domain.EnglishPracticeStudioState
import com.selfcarehero.nativeapp.domain.EnglishStudioSummarySnapshot
import com.selfcarehero.nativeapp.domain.ExerciseEvaluationOutcome
import com.selfcarehero.nativeapp.ui.EnglishTtsController
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.TtsPlaybackAvailability
import com.selfcarehero.nativeapp.ui.applyEnglishBaselinePlacement
import com.selfcarehero.nativeapp.ui.closeEnglishStudio
import com.selfcarehero.nativeapp.ui.completeEnglishLesson
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.openEnglishLesson
import com.selfcarehero.nativeapp.ui.openEnglishScenario
import com.selfcarehero.nativeapp.ui.openEnglishStudio
import com.selfcarehero.nativeapp.ui.retryEnglishExercise
import com.selfcarehero.nativeapp.ui.scheduleEnglishStudioTimeBlock
import com.selfcarehero.nativeapp.ui.selectEnglishLevel
import com.selfcarehero.nativeapp.ui.selectEnglishStudioMode
import com.selfcarehero.nativeapp.ui.submitEnglishExerciseAnswer
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import androidx.compose.foundation.selection.toggleable

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnglishPracticeStudioWorkspaceOverlay(
    viewModel: SanctuaryViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val appState by viewModel.appState.collectAsState()
    var today by remember { mutableStateOf(DateTimeUtils.todayStr()) }
    val lowEnergy = appState.lowEnergyMode || appState.mvdModeEnabled == true

    val studio = remember(appState.englishPracticeStudio) {
        EnglishPracticeStudioEngine.sanitizeState(appState.englishPracticeStudio)
    }
    val summary = remember(appState.englishPracticeStudio, appState.lowEnergyMode, appState.mvdModeEnabled, today) {
        EnglishPracticeStudioEngine.computeStudioSummary(appState, today)
    }
    val activeLesson = remember(studio.activeLessonId) {
        EnglishFlagshipCurriculumCatalog.lessonById(studio.activeLessonId)
            ?: EnglishFlagshipCurriculumCatalog.orderedLessons().first()
    }

    val ttsController = remember(context.applicationContext) {
        EnglishTtsController(context)
    }
    val ttsAvailability by ttsController.availability.collectAsState()
    val isTtsSpeaking by ttsController.isSpeaking.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val freshToday = DateTimeUtils.todayStr()
        if (freshToday != today) today = freshToday
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        ttsController.stop()
    }
    DisposableEffect(ttsController) {
        onDispose { ttsController.shutdown() }
    }

    val learnPal = style.categoryPalette("learning")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Editorial Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(style.bg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "Back from English Studio" }
                    ) {
                        Icon(
                            imageVector = CairnIcons.ChevronLeft,
                            contentDescription = null,
                            tint = style.text
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Everyday English Studio",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = style.displayFontFamily
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "${summary.completedLessonsCount}/${summary.totalLessonsCount} lessons · ${summary.speakingSessionsCount} spoken · ${summary.completedScenariosCount}/${summary.totalScenariosCount} dialogues",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CairnSelectChip(
                    label = "Schedule",
                    selected = false,
                    onClick = { viewModel.scheduleEnglishStudioTimeBlock(activeLesson.id) },
                    categoryKey = "learning"
                )
            }

            if (lowEnergy) {
                Surface(
                    color = learnPal.soft,
                    border = BorderStroke(1.dp, learnPal.border),
                    shape = RoundedCornerShape(style.smallCorner),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Low-Energy Mode active · 2-minute gentle speaking reps & shorter reviews prioritized.",
                        style = MaterialTheme.typography.labelSmall,
                        color = learnPal.ink,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            val tabs = listOf(
                "path" to "Path",
                "lesson" to "Lesson",
                "speaking" to "Speak",
                "scenarios" to "Dialogues",
                "review" to if (summary.dueReviewCount > 0) "Review (${summary.dueReviewCount})" else "Review"
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(tabs, key = { it.first }) { (modeId, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = studio.activeStudioMode == modeId,
                        onClick = { viewModel.selectEnglishStudioMode(modeId) },
                        categoryKey = "learning"
                    )
                }
            }
            CairnEditorialDivider()
        }

        // Scrollable Workspace Body
        val workspaceListState = rememberLazyListState()
        LaunchedEffect(studio.activeStudioMode) {
            workspaceListState.scrollToItem(0)
        }
        LazyColumn(
            state = workspaceListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "studio_mode_${studio.activeStudioMode}") {
                when (studio.activeStudioMode) {
                    "lesson" -> EnglishGuidedLessonPlayerContent(
                        appState = appState,
                        studio = studio,
                        lesson = activeLesson,
                        ttsAvailability = ttsAvailability,
                        onSpeakText = { txt, rate -> ttsController.speak(txt, rate) },
                        viewModel = viewModel
                    )
                    "speaking" -> EnglishSpeakingStudioContent(
                        appState = appState,
                        studio = studio,
                        activeLesson = activeLesson,
                        ttsAvailability = ttsAvailability,
                        isTtsSpeaking = isTtsSpeaking,
                        onSpeakText = { txt, rate -> ttsController.speak(txt, rate) },
                        onStopSpeak = { ttsController.stop() },
                        viewModel = viewModel
                    )
                    "scenarios" -> EnglishConversationScenariosContent(
                        studio = studio,
                        ttsAvailability = ttsAvailability,
                        onSpeakText = { txt, rate -> ttsController.speak(txt, rate) },
                        viewModel = viewModel
                    )
                    "review" -> EnglishReviewAndPlaybooksContent(
                        studio = studio,
                        summary = summary,
                        todayStr = today,
                        ttsAvailability = ttsAvailability,
                        onSpeakText = { txt, rate -> ttsController.speak(txt, rate) },
                        viewModel = viewModel
                    )
                    else -> EnglishStudioPathOverviewContent(
                        studio = studio,
                        summary = summary,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EnglishStudioPathOverviewContent(
    studio: EnglishPracticeStudioState,
    summary: EnglishStudioSummarySnapshot,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val learnPal = style.categoryPalette("learning")
    val rec = summary.primaryRecommendation
    val selectedLevel = EnglishFlagshipCurriculumCatalog.LEVELS.firstOrNull { it.id == studio.selectedLevelId }
        ?: EnglishFlagshipCurriculumCatalog.LEVELS.first()
    var showPlacementEditor by rememberSaveable { mutableStateOf(!studio.placementCompleted) }
    var selectedConfidenceKey by rememberSaveable {
        mutableStateOf(studio.selfBaselineConfidence.ifBlank { "hesitant" })
    }
    var placementGoalInput by rememberSaveable {
        mutableStateOf(studio.selfBaselineGoalContext)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 0. Optional Self-Baseline Placement Card
        if (!studio.placementCompleted || showPlacementEditor) {
            CairnCard(borderColor = learnPal.border) {
                CairnSectionTitle(
                    title = "Set Starting Comfort Level",
                    subtitle = "Calibrate where to start — every level remains browsable anytime",
                    categoryKey = "learning",
                    icon = CairnIcons.Compass
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "avoid" to "Often hesitant (Lv.1)",
                        "hesitant" to "Basic sentences (Lv.2)",
                        "one_on_one" to "1-on-1 chats (Lv.3)",
                        "comfortable" to "Nuance & flow (Lv.5)"
                    ).forEach { (key, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = selectedConfidenceKey == key,
                            onClick = { selectedConfidenceKey = key },
                            categoryKey = "learning"
                        )
                    }
                }
                OutlinedTextField(
                    value = placementGoalInput,
                    onValueChange = { placementGoalInput = it.take(160) },
                    label = { Text("Main speaking goal (optional, e.g. work calls, travel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.applyEnglishBaselinePlacement(
                                confidenceKey = selectedConfidenceKey,
                                goalContext = placementGoalInput
                            )
                            showPlacementEditor = false
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Apply Starting Path")
                    }
                    if (studio.placementCompleted) {
                        CairnSecondaryButton(
                            onClick = { showPlacementEditor = false },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }

        // 1. Recommended Next Step Hero
        CairnCard(borderColor = learnPal.border) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    CategoryIconTile(category = "learning", size = CategoryTileSize.MD)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        CairnTagBadge(
                            text = if (rec.isLowEnergyAdapted) "Low-Energy Recommendation" else "Recommended Next Step",
                            tint = learnPal.ink,
                            background = learnPal.soft,
                            border = learnPal.border
                        )
                        Text(
                            text = rec.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = style.displayFontFamily
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = rec.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }
                CairnTagBadge(text = "${rec.estimatedMinutes}m", isEmber = true)
            }
            Text(
                text = rec.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = style.text
            )
            CairnPrimaryButton(
                onClick = {
                    when {
                        rec.targetScenarioId != null -> viewModel.openEnglishScenario(rec.targetScenarioId)
                        rec.targetLessonId != null -> viewModel.openEnglishLesson(rec.targetLessonId, rec.targetMode)
                        else -> viewModel.selectEnglishStudioMode(rec.targetMode)
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(rec.actionLabel)
            }
        }

        // 2. Progress Snapshot Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CairnStatPill(
                label = "Lessons",
                value = "${summary.completedLessonsCount}/${summary.totalLessonsCount}",
                categoryKey = "learning",
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Spoken",
                value = "${summary.speakingSessionsCount}x",
                categoryKey = "deep-work",
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Dialogues",
                value = "${summary.completedScenariosCount}/${summary.totalScenariosCount}",
                categoryKey = "relationships",
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Due Review",
                value = "${summary.dueReviewCount}",
                categoryKey = "joy",
                modifier = Modifier.weight(1f)
            )
        }

        // 3. Evidence-Backed Weak Areas (only if real data triggered them)
        if (summary.weakDimensions.isNotEmpty()) {
            CairnCard(color = style.emberSoft, borderColor = style.ember.copy(alpha = 0.45f)) {
                CairnSectionTitle(
                    title = "Weak Areas Detected From Practice",
                    subtitle = "Based strictly on your logged mistakes & speaking checks",
                    categoryKey = "joy",
                    icon = CairnIcons.Target
                )
                summary.weakDimensions.take(2).forEach { weak ->
                    CairnSunkenBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = weak.dimension.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    text = weak.evidenceSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    val targetLesson = EnglishFlagshipCurriculumCatalog.orderedLessons()
                                        .firstOrNull { it.dimensionId == weak.dimension.id }
                                    if (targetLesson != null) {
                                        viewModel.openEnglishLesson(targetLesson.id, "lesson")
                                    } else {
                                        viewModel.selectEnglishStudioMode("review")
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Drill", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // 4. 6-Level Curriculum Journey
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    CairnSectionTitle(
                        title = "${EnglishFlagshipCurriculumCatalog.LEVELS.size}-Level Learning Path",
                        subtitle = "${summary.overallProgressPercent}% mastery across ${EnglishFlagshipCurriculumCatalog.MODULES.size} core modules · ${summary.realWorldApplicationsCount} real-life logs",
                        categoryKey = "learning",
                        icon = CairnIcons.Compass
                    )
                }
                if (studio.placementCompleted && !showPlacementEditor) {
                    CairnSelectChip(
                        label = "Adjust",
                        selected = false,
                        onClick = { showPlacementEditor = true },
                        categoryKey = "learning"
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(summary.levelSnapshots, key = { it.level.id }) { lvlSnap ->
                    CairnSelectChip(
                        label = "Lv.${lvlSnap.level.order} (${lvlSnap.completedLessons}/${lvlSnap.totalLessons})",
                        selected = lvlSnap.level.id == selectedLevel.id,
                        onClick = { viewModel.selectEnglishLevel(lvlSnap.level.id) },
                        categoryKey = "learning"
                    )
                }
            }

            val selectedLvlSnap = summary.levelSnapshots.firstOrNull { it.level.id == selectedLevel.id }
                ?: summary.levelSnapshots.firstOrNull()
            CairnSunkenBox(borderColor = learnPal.border) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedLevel.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedLvlSnap?.unlockedByPlacement == true) {
                        CairnTagBadge(text = "Placement Start", isEmber = false)
                    } else if (selectedLvlSnap?.prerequisitesMet == false) {
                        CairnTagBadge(text = "Preview", isEmber = true)
                    }
                }
                Text(
                    text = selectedLevel.focusSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                val pct = selectedLvlSnap?.progressPercent ?: 0
                CairnProgressTrack(
                    progress = (pct / 100f).coerceIn(0f, 1f),
                    categoryKey = "learning",
                    height = 6.dp,
                    contentDescriptionText = "$pct% complete in ${selectedLevel.title}"
                )
            }

            val modules = remember(selectedLevel.id) {
                EnglishFlagshipCurriculumCatalog.modulesForLevel(selectedLevel.id)
            }
            modules.forEach { mod ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = mod.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = learnPal.ink
                    )
                    Text(
                        text = mod.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    val lessons = EnglishFlagshipCurriculumCatalog.lessonsForModule(mod.id)
                    lessons.forEach { lesson ->
                        val prog = studio.lessonProgressById[lesson.id]
                        val isDone = prog?.completed == true
                        val isCurrent = lesson.id == studio.activeLessonId
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = if (isCurrent) learnPal.soft.copy(alpha = 0.7f) else style.surface,
                            border = BorderStroke(1.dp, if (isCurrent) learnPal.border else style.line),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Button) {
                                    viewModel.openEnglishLesson(lesson.id, "lesson")
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = lesson.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    Text(
                                        text = "${lesson.estimatedMinutes}m · ${lesson.objective}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                CairnTagBadge(
                                    text = when {
                                        isDone -> "Done"
                                        isCurrent -> "Active"
                                        else -> "Open"
                                    },
                                    isEmber = isCurrent && !isDone
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EnglishGuidedLessonPlayerContent(
    appState: AppState,
    studio: EnglishPracticeStudioState,
    lesson: EnglishLessonSpec,
    ttsAvailability: TtsPlaybackAvailability,
    onSpeakText: (String, Float) -> Boolean,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val learnPal = style.categoryPalette("learning")
    val lowEnergy = appState.lowEnergyMode || appState.mvdModeEnabled == true
    val progress = studio.lessonProgressById[lesson.id]
    val ordered = remember { EnglishFlagshipCurriculumCatalog.orderedLessons() }
    val lessonIdx = ordered.indexOfFirst { it.id == lesson.id }.coerceAtLeast(0)
    val prevLesson = ordered.getOrNull(lessonIdx - 1)
    val nextLesson = ordered.getOrNull(lessonIdx + 1)

    var confidence by rememberSaveable(lesson.id) {
        mutableIntStateOf(progress?.confidenceRating ?: 4)
    }
    var reflectionNote by rememberSaveable(lesson.id) {
        mutableStateOf(progress?.notes.orEmpty())
    }
    var saveToRecall by rememberSaveable(lesson.id) { mutableStateOf(true) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Prev / Next Lesson Header Card
        CairnCard(borderColor = learnPal.border) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CairnTagBadge(
                    text = "Lesson ${lessonIdx + 1}/${ordered.size}",
                    tint = learnPal.ink,
                    background = learnPal.soft,
                    border = learnPal.border
                )
                if (progress?.completed == true) {
                    CairnTagBadge(text = "Completed ✓", isEmber = false)
                }
            }
            Text(
                text = lesson.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = style.displayFontFamily
                ),
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Goal: ${lesson.objective}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = learnPal.ink
            )
            if (lowEnergy) {
                CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.45f)) {
                    Text(
                        text = "2-Minute Low-Energy Option: ${lesson.lowEnergyTip}",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.emberText
                    )
                }
            }
            Text(
                text = lesson.plainExplanation,
                style = MaterialTheme.typography.bodyMedium,
                color = style.text
            )
            if (lesson.whyItMatters.isNotBlank()) {
                Text(
                    text = "Why it matters: ${lesson.whyItMatters}",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
            CairnSunkenBox(borderColor = learnPal.border) {
                Text(
                    text = "Core Pattern",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = learnPal.ink
                )
                Text(
                    text = lesson.corePattern,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }
            if (lesson.realWorldChallenge.isNotBlank()) {
                CairnSunkenBox {
                    Text(
                        text = "Real-World Challenge",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                    Text(
                        text = lesson.realWorldChallenge,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text
                    )
                }
            }
        }

        // Natural Examples
        CairnCard {
            Text(
                text = "Natural Examples",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            lesson.examples.forEach { ex ->
                CairnSunkenBox {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ex.context,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = learnPal.ink,
                            modifier = Modifier.weight(1f)
                        )
                        if (ttsAvailability == TtsPlaybackAvailability.READY) {
                            CairnSecondaryButton(
                                onClick = { onSpeakText(ex.naturalLine, studio.preferredSpeechRate) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(CairnIcons.Volume2, contentDescription = "Listen", modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Listen", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Text(
                        text = "\"${ex.naturalLine}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.text
                    )
                    Text(
                        text = "Why it works: ${ex.whyItWorks}",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }
        }

        // Common Mistakes -> Natural Corrections
        CairnCard {
            Text(
                text = "Common Mistakes & Natural Upgrades",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            lesson.commonMistakes.forEach { mistake ->
                CairnSunkenBox {
                    Text(
                        text = "Awkward / Literal: \"${mistake.awkwardOrLiteral}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.danger
                    )
                    Text(
                        text = "Natural: \"${mistake.naturalCorrection}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = style.ok
                    )
                    Text(
                        text = mistake.whyCorrectionWorks,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }
        }

        // Guided Interactive Exercises (Require submission BEFORE showing feedback!)
        CairnCard(borderColor = learnPal.border) {
            CairnSectionTitle(
                title = "Guided Practice Exercises (${lesson.exercises.size})",
                subtitle = "Test your instinct first — feedback reveals after submitting",
                categoryKey = "learning",
                icon = CairnIcons.Lightbulb
            )
            lesson.exercises.forEachIndexed { idx, exercise ->
                val savedAnswer = progress?.exerciseAnswers?.get(exercise.id)
                val savedCorrect = progress?.exerciseCorrect?.get(exercise.id)
                var selectedChoice by rememberSaveable(lesson.id, exercise.id) {
                    mutableStateOf(savedAnswer.orEmpty())
                }
                val isTextExercise = exercise.kind in setOf("open_draft", "sentence_build", "fill_blank", "error_correction")
                var draftInput by rememberSaveable(lesson.id, exercise.id) {
                    mutableStateOf(if (isTextExercise) savedAnswer.orEmpty() else "")
                }
                var orderedTokensJoined by rememberSaveable(lesson.id, exercise.id) {
                    mutableStateOf(if (exercise.kind == "order_words") savedAnswer.orEmpty() else "")
                }
                val placedTokens = remember(orderedTokensJoined) {
                    if (orderedTokensJoined.isBlank()) emptyList()
                    else orderedTokensJoined.split(EnglishPracticeStudioEngine.TOKEN_SEPARATOR).filter { it.isNotBlank() }
                }
                var lastOutcome by remember(lesson.id, exercise.id) {
                    mutableStateOf<ExerciseEvaluationOutcome?>(null)
                }

                CairnSunkenBox(
                    borderColor = when (savedCorrect) {
                        true -> style.ok.copy(alpha = 0.5f)
                        false -> style.ember.copy(alpha = 0.5f)
                        null -> style.lineStrong
                    }
                ) {
                    Text(
                        text = "Exercise ${idx + 1}: ${exercise.prompt}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    when {
                        exercise.kind == "order_words" -> {
                            Text(
                                text = "Tap phrase blocks in natural speaking order:",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = style.bg,
                                border = BorderStroke(1.dp, style.lineStrong),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (placedTokens.isEmpty()) "Your sentence will appear here..."
                                    else placedTokens.joinToString(" "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (placedTokens.isEmpty()) style.text3 else style.text,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                exercise.wordBankTokens.forEach { token ->
                                    val alreadyUsedCount = placedTokens.count { it == token }
                                    val totalTokenCount = exercise.wordBankTokens.count { it == token }
                                    val canPick = alreadyUsedCount < totalTokenCount
                                    CairnSelectChip(
                                        label = token,
                                        selected = !canPick,
                                        onClick = {
                                            if (canPick) {
                                                orderedTokensJoined = (placedTokens + token)
                                                    .joinToString(EnglishPracticeStudioEngine.TOKEN_SEPARATOR)
                                            }
                                        },
                                        categoryKey = "learning"
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CairnPrimaryButton(
                                    onClick = {
                                        lastOutcome = viewModel.submitEnglishExerciseAnswer(
                                            lessonId = lesson.id,
                                            exerciseId = exercise.id,
                                            submittedInput = orderedTokensJoined
                                        )
                                    },
                                    enabled = placedTokens.isNotEmpty(),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text("Check Order")
                                }
                                if (placedTokens.isNotEmpty()) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            orderedTokensJoined = placedTokens.dropLast(1)
                                                .joinToString(EnglishPracticeStudioEngine.TOKEN_SEPARATOR)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Undo")
                                    }
                                }
                                if (placedTokens.isNotEmpty() || savedAnswer != null) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            lastOutcome = null
                                            orderedTokensJoined = ""
                                            viewModel.retryEnglishExercise(lesson.id, exercise.id)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Clear")
                                    }
                                }
                            }
                        }

                        isTextExercise -> {
                            if (exercise.kind == "error_correction" && exercise.erroneousSentence.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(style.smallCorner),
                                    color = style.emberSoft,
                                    border = BorderStroke(1.dp, style.ember.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Fix this line: \"${exercise.erroneousSentence}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.emberText,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            if (exercise.kind == "fill_blank" && exercise.blankTemplate.isNotBlank()) {
                                Text(
                                    text = exercise.blankTemplate,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = learnPal.ink
                                )
                                if (exercise.wordBankTokens.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        exercise.wordBankTokens.forEach { suggestion ->
                                            CairnSelectChip(
                                                label = suggestion,
                                                selected = draftInput.trim().equals(suggestion, ignoreCase = true),
                                                onClick = { draftInput = suggestion },
                                                categoryKey = "learning"
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = draftInput,
                                onValueChange = { draftInput = it },
                                label = {
                                    Text(
                                        when (exercise.kind) {
                                            "fill_blank" -> "Missing phrase"
                                            "error_correction" -> "Write the natural version"
                                            "sentence_build" -> "Build your sentence"
                                            else -> "Write your response"
                                        }
                                    )
                                },
                                minLines = if (exercise.kind == "fill_blank") 1 else 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Hint: ${exercise.hint}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CairnPrimaryButton(
                                    onClick = {
                                        lastOutcome = viewModel.submitEnglishExerciseAnswer(
                                            lessonId = lesson.id,
                                            exerciseId = exercise.id,
                                            submittedInput = draftInput
                                        )
                                    },
                                    enabled = draftInput.isNotBlank(),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text(if (exercise.kind == "fill_blank") "Check Answer" else "Check My Draft")
                                }
                                if (savedAnswer != null) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            lastOutcome = null
                                            draftInput = ""
                                            viewModel.retryEnglishExercise(lesson.id, exercise.id)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }

                        else -> {
                            exercise.options.forEach { opt ->
                                val isSelected = selectedChoice == opt.id
                                Surface(
                                    shape = RoundedCornerShape(style.smallCorner),
                                    color = if (isSelected) learnPal.soft else style.bg,
                                    border = BorderStroke(1.dp, if (isSelected) learnPal.main else style.line),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(style.smallCorner))
                                        .clickable(role = Role.RadioButton) { selectedChoice = opt.id }
                                ) {
                                    Text(
                                        text = opt.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CairnPrimaryButton(
                                    onClick = {
                                        lastOutcome = viewModel.submitEnglishExerciseAnswer(
                                            lessonId = lesson.id,
                                            exerciseId = exercise.id,
                                            submittedInput = selectedChoice
                                        )
                                    },
                                    enabled = selectedChoice.isNotBlank(),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text("Check Answer")
                                }
                                if (savedAnswer != null) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            lastOutcome = null
                                            selectedChoice = ""
                                            viewModel.retryEnglishExercise(lesson.id, exercise.id)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }

                    // Show evaluation ONLY after user submitted an attempt!
                    if (lastOutcome != null || savedAnswer != null) {
                        val passedNow = lastOutcome?.isCorrect ?: (savedCorrect == true)
                        val fbHeadline = lastOutcome?.feedbackHeadline
                            ?: if (passedNow) "Completed cleanly" else "Queued for review"
                        val fbDetail = lastOutcome?.detailedFeedback ?: exercise.explanation
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = if (passedNow) style.okSoft else style.emberSoft,
                            border = BorderStroke(1.dp, if (passedNow) style.ok.copy(alpha = 0.45f) else style.ember.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = fbHeadline,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (passedNow) style.ok else style.emberText
                                )
                                Text(
                                    text = fbDetail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text
                                )
                                val dims = lastOutcome?.evaluatedDimensions.orEmpty()
                                if (dims.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        dims.entries.forEach { (dimName, verdict) ->
                                            CairnTagBadge(text = "$dimName: $verdict", isEmber = !passedNow)
                                        }
                                    }
                                }
                                lastOutcome?.disclaimerNote?.let { note ->
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text3
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Complete Lesson + Next Step Actions
        CairnCard {
            Text(
                text = "Wrap Up & Log Confidence",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "How natural does this pattern feel right now? ($confidence/5)",
                style = MaterialTheme.typography.labelMedium,
                color = style.text2
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { rating ->
                    CairnSelectChip(
                        label = "$rating",
                        selected = confidence == rating,
                        onClick = { confidence = rating },
                        categoryKey = "learning"
                    )
                }
            }
            OutlinedTextField(
                value = reflectionNote,
                onValueChange = { reflectionNote = it },
                label = { Text("Personal phrase or takeaway note (optional)") },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(style.smallCorner))
                    .toggleable(
                        value = saveToRecall,
                        role = Role.Checkbox,
                        onValueChange = { saveToRecall = it }
                    )
                    .padding(vertical = 4.dp)
            ) {
                Checkbox(checked = saveToRecall, onCheckedChange = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Save core takeaway as an SM-2 Memory Card in Recall",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
            }

            val hasCompletionEvidence = progress?.completed == true ||
                lowEnergy ||
                EnglishPracticeStudioEngine.hasMinimumEvidenceToCompleteLesson(studio, lesson.id)
            if (!hasCompletionEvidence) {
                Text(
                    text = "Attempt 1 exercise or speaking drill above to unlock honest completion.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.emberText
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(
                    onClick = {
                        viewModel.completeEnglishLesson(
                            lessonId = lesson.id,
                            confidenceRating = confidence,
                            lowEnergyAdapted = lowEnergy,
                            notes = reflectionNote,
                            saveToRecallCard = saveToRecall
                        )
                    },
                    enabled = hasCompletionEvidence,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(if (progress?.completed == true) "Save Review" else "Complete Lesson")
                }
                CairnSecondaryButton(
                    onClick = { viewModel.openEnglishLesson(lesson.id, "speaking") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Volume2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Speak Aloud")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (prevLesson != null) {
                    CairnSecondaryButton(
                        onClick = { viewModel.openEnglishLesson(prevLesson.id, "lesson") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Previous", style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }
                if (nextLesson != null) {
                    CairnSecondaryButton(
                        onClick = { viewModel.openEnglishLesson(nextLesson.id, "lesson") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Next Lesson", style = MaterialTheme.typography.labelSmall)
                        Icon(CairnIcons.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

/**
 * Reusable Flagship Entry & Recommendation Card embedded cleanly on TodayScreen & GrowthScreen (Library Studio).
 */
@Composable
fun EnglishFlagshipEntryCard(
    appState: AppState,
    todayStr: String,
    viewModel: SanctuaryViewModel,
    compactMode: Boolean = false
) {
    val style = LocalSanctuaryStyle.current
    val learnPal = style.categoryPalette("learning")
    val summary = remember(appState.englishPracticeStudio, appState.lowEnergyMode, appState.mvdModeEnabled, todayStr) {
        EnglishPracticeStudioEngine.computeStudioSummary(appState, todayStr)
    }
    val rec = summary.primaryRecommendation

    CairnCard(borderColor = learnPal.border) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIconTile(category = "learning", size = CategoryTileSize.SM)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Everyday English Speaking Studio",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = style.displayFontFamily
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "${summary.completedLessonsCount}/${summary.totalLessonsCount} lessons · ${summary.speakingSessionsCount} spoken · ${summary.dueReviewCount} due review",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = learnPal.ink
                    )
                }
            }
            CairnTagBadge(
                text = if (rec.isLowEnergyAdapted) "${rec.estimatedMinutes}m Gentle" else "${rec.estimatedMinutes}m",
                isEmber = true
            )
        }

        Text(
            text = rec.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.text
        )
        if (!compactMode) {
            Text(
                text = rec.reason,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnPrimaryButton(
                onClick = {
                    viewModel.openEnglishStudio(
                        mode = rec.targetMode,
                        lessonId = rec.targetLessonId,
                        scenarioId = rec.targetScenarioId
                    )
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text(rec.actionLabel)
            }
            CairnSecondaryButton(
                onClick = { viewModel.openEnglishStudio(mode = "speaking") },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(CairnIcons.Volume2, contentDescription = "Open Speaking Practice", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Speak", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
