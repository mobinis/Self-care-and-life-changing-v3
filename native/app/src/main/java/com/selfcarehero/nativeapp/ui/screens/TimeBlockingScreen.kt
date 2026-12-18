package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.CircadianPhase
import com.selfcarehero.nativeapp.domain.CircadianSleepEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingMode
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addCustomCategory
import com.selfcarehero.nativeapp.ui.archiveCustomCategory
import com.selfcarehero.nativeapp.ui.autoSlotTimeBlockToSkyWindow
import com.selfcarehero.nativeapp.ui.combineAdjacentTimeBlocks
import com.selfcarehero.nativeapp.ui.completeTimeBlockWithCheckIn
import com.selfcarehero.nativeapp.ui.consumePendingCreateTimeBlockSlot
import com.selfcarehero.nativeapp.ui.copyDayPlan
import com.selfcarehero.nativeapp.ui.createRecoveryAdaptationBlock
import com.selfcarehero.nativeapp.ui.deleteTimeBlock
import com.selfcarehero.nativeapp.ui.deleteUnplannedTimeLog
import com.selfcarehero.nativeapp.ui.dismissTimerRecoveredNotice
import com.selfcarehero.nativeapp.ui.duplicateTimeBlock
import com.selfcarehero.nativeapp.ui.extendPersistedTimer
import com.selfcarehero.nativeapp.ui.finishPersistedTimer
import com.selfcarehero.nativeapp.ui.openFocusSession
import com.selfcarehero.nativeapp.ui.pauseOrRetireTimeBlock
import com.selfcarehero.nativeapp.ui.pausePersistedTimer
import com.selfcarehero.nativeapp.ui.pauseTimeBlock
import com.selfcarehero.nativeapp.ui.performDailyShutdown
import com.selfcarehero.nativeapp.ui.quickCreateTimeBlock
import com.selfcarehero.nativeapp.ui.renameCustomCategory
import com.selfcarehero.nativeapp.ui.rescheduleTimeBlock
import com.selfcarehero.nativeapp.ui.resizeTimeBlock
import com.selfcarehero.nativeapp.ui.resumePersistedTimer
import com.selfcarehero.nativeapp.ui.resumeTimeBlock
import com.selfcarehero.nativeapp.ui.resumeWorkFromRest
import com.selfcarehero.nativeapp.ui.savePastTimeLog
import com.selfcarehero.nativeapp.ui.saveTimeBlock
import com.selfcarehero.nativeapp.ui.skipTimeBlock
import com.selfcarehero.nativeapp.ui.splitConsecutiveRange
import com.selfcarehero.nativeapp.ui.splitTimeBlock
import com.selfcarehero.nativeapp.ui.startFieldbookStepMode
import com.selfcarehero.nativeapp.ui.startPersistedTimer
import com.selfcarehero.nativeapp.ui.startPersistedTimerRest
import com.selfcarehero.nativeapp.ui.startTimeBlock
import com.selfcarehero.nativeapp.ui.switchBlockScopeVariant
import com.selfcarehero.nativeapp.ui.syncWholeSessionDayNote
import com.selfcarehero.nativeapp.ui.toggleCompleteTimeBlock
import com.selfcarehero.nativeapp.ui.updateTimeBlockingSettings
import com.selfcarehero.nativeapp.ui.components.BoundIsolatedHostSlotSection
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnInkLight
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnPaperDarkInk
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull
import java.time.LocalTime
import java.time.YearMonth
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeBlockingScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val isStateLoading by viewModel.isStateLoading.collectAsState()
    val stateLoadError by viewModel.stateLoadError.collectAsState()
    val timeBlockSlotContributions by viewModel.timeBlockSlotContributions.collectAsState()
    val today = remember { DateTimeUtils.todayStr() }
    var selectedDate by rememberSaveable { mutableStateOf(today) }
    var mainTab by rememberSaveable { mutableStateOf("now") }
    val activeMode = remember(mainTab) { TimeBlockLifecycleEngine.normalizeMode(mainTab) }
    var timelineStyle by rememberSaveable(appState.activeTimeBlockingViewStyle) {
        mutableStateOf(
            when (val activeStyle = appState.activeTimeBlockingViewStyle) {
                "3day", "week", "month", "schedule", "stream" -> activeStyle
                else -> "grid"
            }
        )
    }
    var categoryFilter by rememberSaveable { mutableStateOf("all") }
    var showCategoryFilterStrip by rememberSaveable { mutableStateOf(false) }
    var showToolsDrawer by rememberSaveable { mutableStateOf(false) }

    var agendaQuery by rememberSaveable { mutableStateOf("") }
    var agendaStatus by rememberSaveable { mutableStateOf("all") }
    var backlogQuery by rememberSaveable { mutableStateOf("") }
    var showIdeasDrawer by rememberSaveable { mutableStateOf(false) }

    var currentMinutes by remember { mutableIntStateOf(LocalTime.now().let { it.hour * 60 + it.minute }) }
    LaunchedEffect(Unit) {
        while (true) {
            currentMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
            delay(30_000L)
        }
    }

    var editingBlock by remember { mutableStateOf<TimeBlockTask?>(null) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var createDefaultTime by remember { mutableStateOf("09:00") }
    val pendingCreateSlot by viewModel.pendingCreateTimeBlockSlot.collectAsState()
    LaunchedEffect(pendingCreateSlot) {
        pendingCreateSlot?.let { slot ->
            createDefaultTime = slot
            editingBlock = null
            showBlockDialog = true
            viewModel.consumePendingCreateTimeBlockSlot()
        }
    }
    var checkInTarget by remember { mutableStateOf<TimeBlockTask?>(null) }
    var deletedUndoBlock by remember { mutableStateOf<TimeBlockTask?>(null) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var showPastTimeDialog by rememberSaveable { mutableStateOf(false) }
    var editingPastLogId by rememberSaveable { mutableStateOf<String?>(null) }
    var pastLogOriginBlockId by rememberSaveable { mutableStateOf<String?>(null) }
    var showShutdownDialog by remember { mutableStateOf(false) }
    var showScheduleSettings by remember { mutableStateOf(false) }

    val existingNote = remember(selectedDate, appState.timeBlockingDaySessions, appState.jr) {
        appState.timeBlockingDaySessions.orEmpty()[selectedDate]?.wholeSessionNote
            ?: appState.jr.firstOrNull { it.timeBlockingSessionDate == selectedDate || it.d == selectedDate }?.t
            ?: ""
    }
    var dayNoteDraft by remember(selectedDate, existingNote) { mutableStateOf(existingNote) }

    val tbState = remember(appState) { TimeBlockingEngine.syncTimeBlockingFromAppState(appState) }
    val categoryMap = remember(tbState.categories) { tbState.categories.associateBy { it.id } }

    val dateTasks = remember(tbState.tasks, selectedDate, categoryFilter) {
        val raw = tbState.tasks.filter {
            it.date == selectedDate && (categoryFilter == "all" || it.category == categoryFilter)
        }
        TimeBlockingEngine.sortTimeBlockTasksChronologically(raw)
    }
    val timelineTasks = remember(dateTasks) { dateTasks.filter { it.inTimeline } }
    val connectedDayBlocks = remember(appState.connectedTimeBlocks, selectedDate) {
        appState.connectedTimeBlocks.orEmpty().filter { it.date == selectedDate }
    }
    val metrics = remember(tbState.tasks, selectedDate) {
        TimeBlockingEngine.computeDailyTimeMetrics(tbState.tasks, selectedDate)
    }
    val dayGaps = remember(connectedDayBlocks, tbState.settings) {
        TimeBlockingEngine.findTimelineGaps(connectedDayBlocks, tbState.settings.startHour, tbState.settings.endHour)
    }
    val pendingCheckIns = remember(timelineTasks, selectedDate, today, currentMinutes) {
        timelineTasks.filter { t ->
            if (t.checkInStatus == "resolved") return@filter false
            val startM = DateTimeUtils.parseTimeMinutes(t.scheduledTime.ifBlank { "09:00" })
            val endM = t.plannedEndTime?.takeIf { it.isNotBlank() }?.let { DateTimeUtils.parseTimeMinutes(it) }
                ?: (startM + max(15, t.estimatedDurationMinutes))
            if (selectedDate == today) currentMinutes >= endM else selectedDate < today
        }
    }
    val isLowEnergy = appState.lowEnergyMode || appState.mvdModeEnabled == true
    val filteredAllTasks = remember(tbState.tasks, categoryFilter) {
        if (categoryFilter == "all") tbState.tasks else tbState.tasks.filter { it.category == categoryFilter }
    }
    var selectedCanvas by rememberSaveable(tbState.settings.preferredCanvasMode) {
        mutableStateOf(tbState.settings.preferredCanvasMode ?: "wave")
    }
    val hierarchicalResult = remember(filteredAllTasks, selectedDate, currentMinutes, today, isLowEnergy, tbState.settings) {
        runCatching {
            TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(
                tasks = filteredAllTasks,
                selectedDate = selectedDate,
                todayStr = today,
                nowMinutes = if (selectedDate == today) currentMinutes else DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
                lowEnergyMode = isLowEnergy,
                settings = tbState.settings
            )
        }
    }
    val waveDialProjection = remember(filteredAllTasks, selectedDate, currentMinutes, today, isLowEnergy, tbState.settings, categoryMap) {
        runCatching {
            TimeBlockLifecycleEngine.buildWaveAndDialProjection(
                tasks = filteredAllTasks,
                selectedDate = selectedDate,
                todayStr = today,
                nowMinutes = if (selectedDate == today) currentMinutes else DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
                lowEnergyMode = isLowEnergy,
                settings = tbState.settings,
                categoryMap = categoryMap
            )
        }.getOrNull()
    }
    val dayOverview = remember(tbState, selectedDate) {
        TimeBlockingAnalytics.computeDayTimeSpentOverview(tbState = tbState, dateStr = selectedDate)
    }
    val allocationSegments = remember(tbState, selectedDate, appState.circadianConfig) {
        val cfg = appState.circadianConfig ?: CircadianConfig()
        TimeBlockingAnalytics.buildDayAllocationSegments(
            tbState = tbState,
            dateStr = selectedDate,
            wakeTime = cfg.wakeTimeStr,
            bedTime = cfg.bedTimeStr
        )
    }
    val weeklyOverview = remember(tbState, selectedDate) {
        TimeBlockingAnalytics.computeWeeklyTimeOverview(tbState = tbState, anchorDateStr = selectedDate)
    }
    val circadianConfig = appState.circadianConfig ?: CircadianConfig()
    val circadianStatus = remember(currentMinutes, circadianConfig) {
        CircadianSleepEngine.evaluateCircadianStatus(currentMinutes, circadianConfig)
    }
    val cognitiveLoad = remember(timelineTasks, selectedDate) {
        TimeBlockingAnalytics.evaluateCognitiveLoad(tasks = timelineTasks, dateStr = selectedDate)
    }
    val crossAppIdeas = remember(
        appState.roadmapGoals,
        appState.bookResources,
        appState.videoResources,
        appState.jr,
        appState.becomingPathways
    ) {
        TimeBlockingAnalytics.collectCrossAppBlockIdeas(appState)
    }

    val openCreateBlockModal = {
        editingBlock = null
        val nextSlot = TimeBlockLifecycleEngine.findNextFreeTimeSlot(
            tasks = tbState.tasks,
            selectedDate = selectedDate,
            durationMinutes = 30,
            todayStr = today,
            nowMinutes = currentMinutes,
            startHour = tbState.settings.startHour,
            endHour = tbState.settings.endHour
        )
        createDefaultTime = nextSlot?.startTime
            ?: DateTimeUtils.formatMinutesToTime(((currentMinutes / 15) * 15).coerceIn(360, 1380))
        showBlockDialog = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(style.listSpacing)
        ) {
            if (isStateLoading && appState.timeBlocks == null) {
                item {
                    CairnCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = style.ember)
                            Text("Loading offline schedule state...", style = MaterialTheme.typography.bodyMedium, color = style.text)
                        }
                    }
                }
            }

            if (stateLoadError != null || hierarchicalResult.isFailure) {
                val errMsg = stateLoadError ?: hierarchicalResult.exceptionOrNull()?.message ?: "Unable to render timeline state."
                item {
                    CairnCard(
                        color = style.dangerSoft,
                        borderColor = style.danger.copy(alpha = 0.45f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(CairnIcons.AlertTriangle, contentDescription = null, tint = style.danger, modifier = Modifier.size(18.dp))
                            Text("Schedule Recovery Needed", fontWeight = FontWeight.SemiBold, color = style.text)
                        }
                        Text(errMsg, style = MaterialTheme.typography.bodySmall, color = style.text2)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnPrimaryButton(
                                onClick = { viewModel.retryLoadState() },
                                containerColor = style.danger,
                                contentColor = style.onEmber,
                                modifier = Modifier.weight(1f)
                            ) { Text("Retry", style = MaterialTheme.typography.labelMedium) }
                            CairnSecondaryButton(
                                onClick = {
                                    selectedDate = today
                                    categoryFilter = "all"
                                    agendaQuery = ""
                                    backlogQuery = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Reset View", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }

            deletedUndoBlock?.let { undoTarget ->
                item {
                    CairnCard(color = style.surfaceSunken, borderColor = style.lineStrong) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Removed '${undoTarget.title}'",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = style.text,
                                modifier = Modifier.weight(1f)
                            )
                            CairnPrimaryButton(
                                onClick = {
                                    viewModel.saveTimeBlock(undoTarget)
                                    deletedUndoBlock = null
                                }
                            ) { Text("Undo", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }

            when (activeMode) {
                TimeBlockingMode.NOW -> {
                    val timeline = hierarchicalResult.getOrNull()
                    if (timeline != null) {
                        item(key = "tb_now_unified_agenda") {
                            TimeBlockingNowSection(
                                timeline = timeline,
                                nowMinutes = currentMinutes,
                                appState = appState,
                                categoryMap = categoryMap,
                                categoryFilter = categoryFilter,
                                onClearCategoryFilter = { categoryFilter = "all" },
                                onToggleLowEnergy = { viewModel.toggleLowEnergy() },
                                onQuickCreate = { input -> viewModel.quickCreateTimeBlock(input, currentMinutes) },
                                onStartBlock = { blockId -> viewModel.startTimeBlock(blockId) },
                                onPauseBlock = { blockId -> viewModel.pauseTimeBlock(blockId) },
                                onResumeBlock = { blockId -> viewModel.resumeTimeBlock(blockId) },
                                onToggleComplete = { blockId -> viewModel.toggleCompleteTimeBlock(blockId) },
                                onSkipBlock = { blockId -> viewModel.skipTimeBlock(blockId) },
                                onRescheduleBlock = { blockId, target ->
                                    val adjustedTarget = when (target) {
                                        is RescheduleTarget.NextFree -> target.copy(
                                            nowMinutes = currentMinutes,
                                            todayStr = today,
                                            startHour = tbState.settings.startHour,
                                            endHour = tbState.settings.endHour
                                        )
                                        is RescheduleTarget.Recover15m -> target.copy(
                                            todayStr = today,
                                            nowMinutes = currentMinutes
                                        )
                                        else -> target
                                    }
                                    viewModel.rescheduleTimeBlock(blockId, adjustedTarget)
                                },
                                onStartFocus = { block ->
                                    if (appState.activeTimeBlockTimer?.linkedBlockId != block.id) {
                                        viewModel.startPersistedTimer(
                                            blockId = block.id,
                                            title = TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(block),
                                            targetMinutes = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(block),
                                            variant = block.activeScopeVariant
                                        )
                                    }
                                    viewModel.openFocusSession(block.id)
                                },
                                onEditBlock = { editingBlock = it; showBlockDialog = true },
                                onOpenCreateNew = openCreateBlockModal,
                                onOpenUnplannedLog = {
                                    editingPastLogId = null
                                    pastLogOriginBlockId = null
                                    showPastTimeDialog = true
                                },
                                onOpenPlan = { mainTab = TimeBlockingMode.PLAN.id },
                                onOpenReview = { mainTab = TimeBlockingMode.REVIEW.id },
                                onOpenPastLogForBlock = { block ->
                                    editingPastLogId = null
                                    pastLogOriginBlockId = block.id
                                    showPastTimeDialog = true
                                },
                                activeTimer = appState.activeTimeBlockTimer,
                                onStartPersistedTimer = { blockId, title, mins, variant ->
                                    viewModel.startPersistedTimer(blockId, title, mins, variant)
                                },
                                onPauseTimer = { viewModel.pausePersistedTimer() },
                                onResumeTimer = { viewModel.resumePersistedTimer() },
                                onFinishTimer = { viewModel.finishPersistedTimer() },
                                onExtendTimer = { mins -> viewModel.extendPersistedTimer(mins) },
                                onStartRestTimer = { kind, mins -> viewModel.startPersistedTimerRest(kind, mins) },
                                onResumeWorkFromRest = { viewModel.resumeWorkFromRest() },
                                onOpenFullTimer = {
                                    viewModel.openFocusSession(appState.activeTimeBlockTimer?.linkedBlockId)
                                },
                                onDismissTimerRecovered = { viewModel.dismissTimerRecoveredNotice() },
                                onCreateRecoveryAdaptation = { blockId, useMin ->
                                    viewModel.createRecoveryAdaptationBlock(blockId, useMin)
                                },
                                onPauseOrRetirePlan = { blockId, action ->
                                    viewModel.pauseOrRetireTimeBlock(blockId, action)
                                },
                                onJumpToToday = { selectedDate = today },
                                onOpenFieldbookGuide = { guideId, blockId ->
                                    viewModel.startFieldbookStepMode(guideId, blockId)
                                }
                            )
                        }
                    }
                }

                TimeBlockingMode.PLAN -> {
                    val timeline = hierarchicalResult.getOrNull()
                    if (timeline != null) {
                        item(key = "tb_plan_horizon") {
                            val circadianFitPct = remember(timelineTasks, circadianConfig) {
                                CircadianSleepEngine.computeCircadianFitPercent(timelineTasks, circadianConfig)
                            }
                            TimeBlockingPlanSection(
                                timeline = timeline,
                                appState = appState,
                                categoryMap = categoryMap,
                                categoryFilter = categoryFilter,
                                backlogQuery = backlogQuery,
                                onBacklogQueryChange = { backlogQuery = it },
                                onClearCategoryFilter = { categoryFilter = "all" },
                                onStartBlock = { blockId -> viewModel.startTimeBlock(blockId) },
                                onPauseBlock = { blockId -> viewModel.pauseTimeBlock(blockId) },
                                onResumeBlock = { blockId -> viewModel.resumeTimeBlock(blockId) },
                                onToggleComplete = { blockId -> viewModel.toggleCompleteTimeBlock(blockId) },
                                onSkipBlock = { blockId -> viewModel.skipTimeBlock(blockId) },
                                onRescheduleBlock = { blockId, target ->
                                    val adjustedTarget = when (target) {
                                        is RescheduleTarget.NextFree -> target.copy(
                                            nowMinutes = currentMinutes,
                                            todayStr = today,
                                            startHour = tbState.settings.startHour,
                                            endHour = tbState.settings.endHour
                                        )
                                        is RescheduleTarget.Recover15m -> target.copy(
                                            todayStr = today,
                                            nowMinutes = currentMinutes
                                        )
                                        else -> target
                                    }
                                    viewModel.rescheduleTimeBlock(blockId, adjustedTarget)
                                },
                                onStartFocus = { block ->
                                    if (appState.activeTimeBlockTimer?.linkedBlockId != block.id) {
                                        viewModel.startPersistedTimer(
                                            blockId = block.id,
                                            title = TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(block),
                                            targetMinutes = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(block),
                                            variant = block.activeScopeVariant
                                        )
                                    }
                                    viewModel.openFocusSession(block.id)
                                },
                                onEditBlock = { editingBlock = it; showBlockDialog = true },
                                onCreateAtSlot = { slotTime ->
                                    editingBlock = null
                                    createDefaultTime = slotTime
                                    showBlockDialog = true
                                },
                                onOpenCreateNew = openCreateBlockModal,
                                onOpenSplitRange = { showSplitDialog = true },
                                selectedCanvas = selectedCanvas,
                                onSelectCanvas = { selectedCanvas = it },
                                waveDialProjection = waveDialProjection,
                                ambientGradientEnabled = tbState.settings.ambientGradientEnabled != false,
                                onJumpToDate = { selectedDate = it },
                                onCopyDayPlan = { src, dst -> viewModel.copyDayPlan(src, dst) },
                                onResizeBlock = { id, newDur -> viewModel.resizeTimeBlock(id, newDur) },
                                onDuplicateBlock = { id -> viewModel.duplicateTimeBlock(id, selectedDate) },
                                onCombineAdjacent = { a, b -> viewModel.combineAdjacentTimeBlocks(a, b) },
                                onSwitchVariant = { id, v -> viewModel.switchBlockScopeVariant(id, v) },
                                onPauseOrRetirePlan = { id, action -> viewModel.pauseOrRetireTimeBlock(id, action) },
                                onSplitBlock = { id -> viewModel.splitTimeBlock(id) },
                                onAutoSlotToSky = { id -> viewModel.autoSlotTimeBlockToSkyWindow(id, selectedDate) },
                                circadianConfig = circadianConfig,
                                circadianFitPct = circadianFitPct,
                                scheduleStartHour = tbState.settings.startHour,
                                scheduleEndHour = tbState.settings.endHour,
                                nowMinutes = currentMinutes,
                                onJumpToNow = { mainTab = TimeBlockingMode.NOW.id },
                                onQuickCreateFlexible = { title, mins ->
                                    viewModel.quickCreateTimeBlock(
                                        com.selfcarehero.nativeapp.domain.QuickCreateBlockInput(
                                            title = title,
                                            date = selectedDate,
                                            durationMinutes = mins,
                                            placement = com.selfcarehero.nativeapp.domain.QuickPlacement.UNSCHEDULED
                                        ),
                                        currentMinutes
                                    )
                                },
                                onOpenSettings = { showScheduleSettings = true },
                                crossAppIdeas = crossAppIdeas,
                                onScheduleCrossAppIdea = { idea ->
                                    viewModel.quickCreateTimeBlock(
                                        com.selfcarehero.nativeapp.domain.QuickCreateBlockInput(
                                            title = idea.title,
                                            date = selectedDate,
                                            durationMinutes = idea.suggestedMinutes,
                                            category = idea.suggestedCategory,
                                            placement = com.selfcarehero.nativeapp.domain.QuickPlacement.NEXT_FREE,
                                            notes = idea.subtitle,
                                            linkedEntityType = idea.linkedEntityType,
                                            linkedEntityId = idea.linkedEntityId
                                        ),
                                        currentMinutes
                                    )
                                }
                            )
                        }
                    }
                }

                TimeBlockingMode.REVIEW -> {
                    item(key = "tb_review_ledger") {
                        TimeBlockingReviewTabSection(
                            selectedDate = selectedDate,
                            tbState = tbState,
                            dayOverview = dayOverview,
                            weeklyOverview = weeklyOverview,
                            pendingCheckIns = pendingCheckIns,
                            allocationSegments = allocationSegments,
                            dayNoteDraft = dayNoteDraft,
                            onDayNoteDraftChange = { dayNoteDraft = it },
                            onSaveDayNote = { viewModel.syncWholeSessionDayNote(selectedDate, dayNoteDraft) },
                            onOpenUnplannedLog = {
                                editingPastLogId = null
                                pastLogOriginBlockId = null
                                showPastTimeDialog = true
                            },
                            onOpenCheckIn = { checkInTarget = it },
                            onOpenShutdown = { showShutdownDialog = true },
                            onUpdateSettings = { viewModel.updateTimeBlockingSettings(it) },
                            onAddCategory = { n, icon, hex -> viewModel.addCustomCategory(n, icon, hex) },
                            onRenameCategory = { id, newName -> viewModel.renameCustomCategory(id, newName) },
                            onArchiveCategory = { id, archived -> viewModel.archiveCustomCategory(id, archived) },
                            onJumpToNowDate = { targetDate ->
                                selectedDate = targetDate
                                mainTab = TimeBlockingMode.NOW.id
                            },
                            appState = appState,
                            onEditPastLog = { log ->
                                editingPastLogId = log.id
                                pastLogOriginBlockId = null
                                showPastTimeDialog = true
                            },
                            onDeletePastLog = { logId -> viewModel.deleteUnplannedTimeLog(logId) },
                            onJumpToPlanDate = { targetDate ->
                                selectedDate = targetDate
                                mainTab = TimeBlockingMode.PLAN.id
                            }
                        )
                    }
                }
            }

            if (timeBlockSlotContributions.isNotEmpty()) {
                item(key = "timeblock_plugin_slot") {
                    BoundIsolatedHostSlotSection(
                        slotId = PluginSlotId.TIME_BLOCK_COMPANION.id,
                        contributions = timeBlockSlotContributions,
                        viewModel = viewModel,
                        onNavigate = onNavigate
                    )
                }
            }
        }

        // Bottom-anchored Now | Plan | Review switcher (Ink & Ember)
        Surface(
            color = style.surface,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = style.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TimeBlockingMode.entries.forEach { mode ->
                        val isSelected = activeMode == mode
                        val icon = when (mode) {
                            TimeBlockingMode.NOW -> CairnIcons.Clock
                            TimeBlockingMode.PLAN -> CairnIcons.Calendar
                            TimeBlockingMode.REVIEW -> CairnIcons.BarChart3
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .clickable { mainTab = mode.id }
                                .semantics {
                                    role = Role.Tab
                                    selected = isSelected
                                }
                                .padding(vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) style.emberText else style.text2,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) style.emberText else style.text2
                            )
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(2.dp)
                                    .background(
                                        if (isSelected) style.ember else style.surface,
                                        RoundedCornerShape(1.dp)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBlockDialog) {
        CreateOrEditTimeBlockDialog(
            initialBlock = editingBlock,
            defaultDate = selectedDate,
            defaultStartTime = createDefaultTime,
            todayStr = today,
            currentMinutes = currentMinutes,
            startHour = tbState.settings.startHour,
            endHour = tbState.settings.endHour,
            categories = tbState.categories,
            allTasks = tbState.tasks,
            systems = appState.systems.orEmpty(),
            roadmapSteps = appState.roadmapSteps,
            measurableTargets = appState.measurableTargets,
            workoutTemplates = appState.workoutTemplates,
            relationshipContacts = appState.relationshipContacts,
            fieldbookGuides = appState.fieldbookGuides.orEmpty(),
            onDismiss = { showBlockDialog = false; editingBlock = null },
            onSave = { viewModel.saveTimeBlock(it) },
            onStartBlock = { viewModel.startTimeBlock(it) },
            onPauseBlock = { viewModel.pauseTimeBlock(it) },
            onResumeBlock = { viewModel.resumeTimeBlock(it) },
            onToggleComplete = { viewModel.toggleCompleteTimeBlock(it) },
            onSkipBlock = { viewModel.skipTimeBlock(it) },
            onRescheduleBlock = { id, target -> viewModel.rescheduleTimeBlock(id, target) },
            onOpenFocus = { block ->
                if (appState.activeTimeBlockTimer?.linkedBlockId != block.id) {
                    viewModel.startPersistedTimer(
                        blockId = block.id,
                        title = TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(block),
                        targetMinutes = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(block),
                        variant = block.activeScopeVariant
                    )
                }
                viewModel.openFocusSession(block.id)
            },
            onOpenFieldbookGuide = { guideId, blockId ->
                viewModel.startFieldbookStepMode(guideId, blockId)
            },
            onOpenCheckIn = { checkInTarget = it },
            onDeleteBlock = { removed ->
                deletedUndoBlock = removed
                viewModel.deleteTimeBlock(removed.id)
            },
            onDuplicateBlock = { blk -> viewModel.duplicateTimeBlock(blk.id, selectedDate) },
            onPauseOrRetirePlan = { id, action -> viewModel.pauseOrRetireTimeBlock(id, action) }
        )
    }

    checkInTarget?.let { target ->
        EndOfBlockCheckInDialog(
            block = target,
            onDismiss = { checkInTarget = null },
            onSubmit = { outcome, dur, act, notes, reason ->
                viewModel.completeTimeBlockWithCheckIn(target.id, outcome, dur, act, notes, reason)
            }
        )
    }

    if (showSplitDialog) {
        ConsecutiveRangeSplitDialog(
            defaultDate = selectedDate,
            categories = tbState.categories,
            onDismiss = { showSplitDialog = false },
            onSplit = { d, start, segs -> viewModel.splitConsecutiveRange(d, start, segments = segs) }
        )
    }

    if (showPastTimeDialog) {
        val editingPastLog = editingPastLogId?.let { targetId ->
            tbState.unplannedTimeLogs.firstOrNull { it.id == targetId }
        }
        UnplannedTimeLogDialog(
            dateStr = selectedDate,
            plannedTasks = tbState.tasks,
            categories = tbState.categories,
            initialLog = editingPastLog,
            initialOriginBlockId = pastLogOriginBlockId,
            connectedTasks = appState.connectedTasks.orEmpty(),
            nodes = appState.nodes,
            onDismiss = {
                showPastTimeDialog = false
                editingPastLogId = null
                pastLogOriginBlockId = null
            },
            onSaveDraft = { draft -> viewModel.savePastTimeLog(draft) },
            onDelete = { logId -> viewModel.deleteUnplannedTimeLog(logId) }
        )
    }

    if (showShutdownDialog) {
        DailyShutdownRitualDialog(
            dateStr = selectedDate,
            tasks = tbState.tasks,
            onDismiss = { showShutdownDialog = false },
            onConfirmShutdown = { roll -> viewModel.performDailyShutdown(selectedDate, roll) }
        )
    }

    if (showScheduleSettings) {
        TimeBlockingScheduleSettingsDialog(
            settings = tbState.settings,
            onDismiss = { showScheduleSettings = false },
            onSave = { viewModel.updateTimeBlockingSettings(it) }
        )
    }
}

@Composable
private fun GoogleCalendarGridCompose(
    tasks: List<TimeBlockTask>,
    selectedDate: String,
    isToday: Boolean,
    currentMinutes: Int,
    startHour: Int = 6,
    endHour: Int = 23,
    categoryMap: Map<String, CategoryTag>,
    onSelectTask: (TimeBlockTask) -> Unit,
    onEditTask: (TimeBlockTask) -> Unit,
    onQuickCreateAtTime: (String) -> Unit,
    onStartFocus: (TimeBlockTask) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val hourHeight = 62.dp
    val totalHeight = hourHeight * (endHour - startHour + 1)
    val density = LocalDensity.current
    val layoutBlocks = remember(tasks, selectedDate, startHour) {
        TimeBlockingEngine.computeGoogleCalendarGridBlocks(tasks, selectedDate, startHour)
    }

    CairnCard(contentPadding = PaddingValues(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("FULL-DAY SCHEDULE", style = CairnSectionKicker, color = style.text2)
            Text("${layoutBlocks.size} blocks · Tap slot to add", style = MaterialTheme.typography.labelSmall, color = style.text2)
        }

        Row(modifier = Modifier.fillMaxWidth().height(totalHeight)) {
            Column(modifier = Modifier.width(46.dp)) {
                for (h in startHour..endHour) {
                    val lbl = when {
                        h == 0 -> "12a"
                        h < 12 -> "${h}a"
                        h == 12 -> "12p"
                        else -> "${h - 12}p"
                    }
                    Box(modifier = Modifier.height(hourHeight).fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
                        Text(lbl, fontSize = 10.sp, fontFamily = CairnMonoFamily, color = style.text2, modifier = Modifier.padding(end = 6.dp, top = 2.dp))
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(totalHeight)
                    .clip(RoundedCornerShape(style.controlCorner))
                    .background(style.surfaceSunken)
                    .pointerInput(selectedDate) {
                        detectTapGestures { offset ->
                            val hourPx = with(density) { hourHeight.toPx() }
                            val clickedTotalMins = startHour * 60 + ((offset.y / hourPx) * 60f).roundToInt()
                            val rounded15 = ((clickedTotalMins / 15) * 15).coerceIn(startHour * 60, endHour * 60)
                            onQuickCreateAtTime(DateTimeUtils.formatMinutesToTime(rounded15))
                        }
                    }
            ) {
                val canvasW = maxWidth
                for (h in startHour..endHour) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = hourHeight * (h - startHour))
                            .height(1.dp)
                            .background(style.line)
                    )
                }

                layoutBlocks.forEach { lb ->
                    val blockColor = parseHexColorOrNull(categoryMap[lb.task.category]?.hexColor)
                        ?: style.primary
                    val blockX = canvasW * lb.leftFraction
                    val blockW = canvasW * lb.widthFraction
                    val blockY = hourHeight * lb.topFractionHours
                    val blockH = (hourHeight * lb.durationHours).coerceAtLeast(32.dp)
                    val isDone = lb.task.completed || lb.task.outcome == "completed"

                    Surface(
                        modifier = Modifier
                            .offset(x = blockX + 2.dp, y = blockY + 1.dp)
                            .width((blockW - 4.dp).coerceAtLeast(36.dp))
                            .height((blockH - 2.dp).coerceAtLeast(30.dp))
                            .clickable { onSelectTask(lb.task) },
                        shape = RoundedCornerShape(style.smallCorner),
                        color = if (isDone) blockColor.copy(alpha = 0.22f) else blockColor.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, blockColor),
                        tonalElevation = 0.dp
                    ) {
                        val blockInkColor = if (isDone) {
                            style.text
                        } else if (blockColor.luminance() > 0.45f) {
                            CairnInkLight
                        } else {
                            CairnPaperDarkInk
                        }
                        val blockActionMinSize = if (blockH >= 48.dp) 48.dp else 32.dp
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${lb.task.scheduledTime} ${lb.task.title}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = blockInkColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (blockH >= 46.dp) {
                                    Text(
                                        text = "${lb.task.estimatedDurationMinutes}m ${if (lb.task.hardAlarmEnabled == true) "· Hard Cue" else ""}",
                                        fontSize = 9.sp,
                                        color = if (isDone) style.text2 else blockInkColor.copy(alpha = 0.88f)
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { onEditTask(lb.task) },
                                    modifier = Modifier.sizeIn(minWidth = blockActionMinSize, minHeight = blockActionMinSize)
                                ) {
                                    Icon(CairnIcons.Edit3, contentDescription = "Edit block ${lb.task.title}", tint = blockInkColor, modifier = Modifier.size(14.dp))
                                }
                                IconButton(
                                    onClick = { onStartFocus(lb.task) },
                                    modifier = Modifier.sizeIn(minWidth = blockActionMinSize, minHeight = blockActionMinSize)
                                ) {
                                    Icon(CairnIcons.Play, contentDescription = "Start focus on ${lb.task.title}", tint = blockInkColor, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                if (isToday && currentMinutes in (startHour * 60)..((endHour + 1) * 60)) {
                    val nowY = hourHeight * ((currentMinutes - startHour * 60) / 60f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = nowY),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = style.ember, shape = RoundedCornerShape(4.dp), tonalElevation = 0.dp) {
                            Text("NOW", fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = style.onEmber, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                        }
                        Box(modifier = Modifier.weight(1f).height(2.dp).background(style.ember))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeBlockRowCard(
    block: TimeBlockTask,
    category: CategoryTag?,
    onCheckIn: () -> Unit,
    onEdit: () -> Unit,
    onFocus: () -> Unit,
    onAdjustMinutes: (Int) -> Unit,
    onSendToPool: () -> Unit,
    onDelete: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pva = remember(block) { TimeBlockingEngine.computeTaskPlannedVsActual(block) }
    val isDone = block.completed || block.outcome == "completed"
    CairnSunkenBox(
        borderColor = if (isDone) style.ok.copy(alpha = 0.45f) else style.line
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = CairnIcons.forEmojiOrKey(category?.icon),
                        contentDescription = null,
                        tint = style.text2,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "${block.scheduledTime}–${pva.plannedEndTime} · ${block.title}",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.text,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                    )
                }
                Text(
                    "Planned ${pva.plannedDurationMinutes}m · Actual ${pva.actualDurationMinutes}m (${pva.differenceLabel})",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text2
                )
            }
            if (block.hardAlarmEnabled == true) {
                Icon(CairnIcons.Bell, contentDescription = "Hard Alarm", tint = style.danger, modifier = Modifier.size(16.dp))
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = { onAdjustMinutes(-15) }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                Icon(CairnIcons.Minus, contentDescription = "-15m", tint = style.text2, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { onAdjustMinutes(15) }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                Icon(CairnIcons.Plus, contentDescription = "+15m", tint = style.text2, modifier = Modifier.size(16.dp))
            }
            CairnSecondaryButton(
                onClick = onFocus,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) { Text("Focus", style = MaterialTheme.typography.labelSmall) }
            CairnPrimaryButton(
                onClick = onCheckIn,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
                Text(if (isDone) "Update" else "Check In", style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = onEdit, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                Icon(CairnIcons.Edit3, contentDescription = "Edit", tint = style.text2, modifier = Modifier.size(16.dp))
            }
            CairnSecondaryButton(
                onClick = onSendToPool,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) { Text("Pool", style = MaterialTheme.typography.labelSmall) }
            IconButton(onClick = onDelete, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                Icon(CairnIcons.Trash2, contentDescription = "Delete", tint = style.danger, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun CalendarSubViewSection(
    subView: String,
    selectedDate: String,
    tasks: List<TimeBlockTask>,
    categoryMap: Map<String, CategoryTag>,
    agendaQuery: String,
    agendaStatus: String,
    onAgendaQueryChange: (String) -> Unit,
    onAgendaStatusChange: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onCheckIn: (TimeBlockTask) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    when (subView) {
        "3day" -> {
            val days = listOf(selectedDate, DateTimeUtils.addDays(selectedDate, 1), DateTimeUtils.addDays(selectedDate, 2))
            SanctuarySectionCard(title = "3-DAY MULTI-COLUMN SCHEDULE") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    days.forEach { dStr ->
                        val dTasks = TimeBlockingEngine.sortTimeBlockTasksChronologically(tasks.filter { it.date == dStr && it.inTimeline })
                        CairnSunkenBox(
                            modifier = Modifier.weight(1f).clickable { onSelectDate(dStr) },
                            borderColor = if (dStr == selectedDate) style.ember else style.line,
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            Text(DateTimeUtils.getDayLabel(dStr), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelSmall, color = style.text)
                            if (dTasks.isEmpty()) {
                                Text("No blocks", fontSize = 10.sp, color = style.text2)
                            } else {
                                dTasks.take(5).forEach { bt ->
                                    Text("${bt.scheduledTime} ${bt.title}", fontSize = 10.sp, color = style.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
        "week" -> {
            val anchor = DateTimeUtils.parseDateISO(selectedDate)
            val monday = anchor.minusDays(((anchor.dayOfWeek.value - 1).toLong()))
            val weekDates = (0..6).map { monday.plusDays(it.toLong()) }
            val workload = remember(tasks, weekDates) { TimeBlockingEngine.computeWeekWorkload(tasks, weekDates) }
            SanctuarySectionCard(title = "WEEK WORKLOAD (${workload.totalWeekHours}h planned · ${workload.completedWeekHours}h done)") {
                if (workload.busiestDay != null) {
                    Text("Busiest: ${workload.busiestDay} · Overloaded days: ${workload.overloadedDayCount}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    workload.days.forEach { day ->
                        Surface(
                            modifier = Modifier.weight(1f).clickable { onSelectDate(day.date) },
                            shape = RoundedCornerShape(style.smallCorner),
                            color = if (day.date == selectedDate) style.emberSoft else style.surfaceSunken,
                            border = BorderStroke(1.dp, if (day.date == selectedDate) style.ember else style.line),
                            tonalElevation = 0.dp
                        ) {
                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(day.dayName, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text("${day.totalHours}h", fontSize = 11.sp, fontFamily = CairnMonoFamily, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text("${day.completedCount}/${day.taskCount}", fontSize = 9.sp, fontFamily = CairnMonoFamily, color = style.text2)
                            }
                        }
                    }
                }
            }
        }
        "month" -> {
            val ym = YearMonth.from(DateTimeUtils.parseDateISO(selectedDate))
            val daysInMonth = (1..ym.lengthOfMonth()).map { ym.atDay(it) }
            SanctuarySectionCard(title = "MONTH GRID · ${ym.month.name} ${ym.year}") {
                daysInMonth.chunked(7).forEach { weekRow ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        weekRow.forEach { date ->
                            val dIso = date.toString()
                            val count = tasks.count { it.date == dIso && it.inTimeline }
                            Surface(
                                modifier = Modifier.weight(1f).clickable { onSelectDate(dIso) },
                                shape = RoundedCornerShape(style.smallCorner),
                                color = if (dIso == selectedDate) MaterialTheme.colorScheme.primary else style.surfaceSunken,
                                tonalElevation = 0.dp
                            ) {
                                Column(modifier = Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "${date.dayOfMonth}",
                                        fontSize = 11.sp,
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (dIso == selectedDate) MaterialTheme.colorScheme.onPrimary else style.text
                                    )
                                    Text(
                                        if (count > 0) "${count}b" else "·",
                                        fontSize = 9.sp,
                                        color = if (dIso == selectedDate) MaterialTheme.colorScheme.onPrimary else style.emberText
                                    )
                                }
                            }
                        }
                        repeat(7 - weekRow.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        "schedule" -> {
            val agenda = remember(tasks, agendaQuery, agendaStatus, selectedDate) {
                TimeBlockingEngine.filterAgendaItems(tasks, query = agendaQuery, filter = agendaStatus, startDate = selectedDate)
            }
            SanctuarySectionCard(title = "CHRONOLOGICAL SCHEDULE (${agenda.size})") {
                OutlinedTextField(value = agendaQuery, onValueChange = onAgendaQueryChange, placeholder = { Text("Search schedule...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all", "pending", "completed").forEach { st ->
                        CairnSelectChip(label = st, selected = agendaStatus == st, onClick = { onAgendaStatusChange(st) })
                    }
                }
                agenda.take(15).forEach { bt ->
                    val catIcon = categoryMap[bt.category]?.icon
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onCheckIn(bt) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.forEmojiOrKey(catIcon),
                                contentDescription = null,
                                tint = style.text2,
                                modifier = Modifier.size(14.dp)
                            )
                            Text("${bt.date} ${bt.scheduledTime} · ${bt.title}", style = MaterialTheme.typography.bodySmall, color = style.text)
                        }
                        Text("${bt.estimatedDurationMinutes}m", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                    }
                }
            }
        }
        else -> {
            val dayList = TimeBlockingEngine.sortTimeBlockTasksChronologically(tasks.filter { it.date == selectedDate && it.inTimeline })
            SanctuarySectionCard(title = "DAY AGENDA (${dayList.size})") {
                dayList.forEach { bt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onCheckIn(bt) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${bt.scheduledTime} · ${bt.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                        Text("${bt.estimatedDurationMinutes}m", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                    }
                }
            }
        }
    }
}

@Composable
fun MetricMiniPill(label: String, value: String, modifier: Modifier = Modifier) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 10.sp, color = style.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily), fontWeight = FontWeight.SemiBold, color = style.text)
        }
    }
}

@Composable
private fun IdeaPullRow(title: String, minutes: Int, onAutoSchedule: (String) -> Unit) {
    val style = LocalSanctuaryStyle.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        CairnSecondaryButton(
            onClick = { onAutoSchedule(title) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text("Schedule ${minutes}m", style = MaterialTheme.typography.labelSmall)
        }
    }
}
