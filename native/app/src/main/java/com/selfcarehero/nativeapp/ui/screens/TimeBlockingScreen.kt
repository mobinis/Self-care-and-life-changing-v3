package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingMode
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.theme.CairnInkLight
import com.selfcarehero.nativeapp.ui.theme.CairnPaperDarkInk
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.CairnTimeAlertRed
import com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeBlockingScreen(
    viewModel: SanctuaryViewModel,
    modifier: Modifier = Modifier
) {
    val appState by viewModel.appState.collectAsState()
    val isStateLoading by viewModel.isStateLoading.collectAsState()
    val stateLoadError by viewModel.stateLoadError.collectAsState()
    val today = remember { DateTimeUtils.todayStr() }
    var selectedDate by rememberSaveable { mutableStateOf(today) }
    var mainTab by rememberSaveable { mutableStateOf("now") } // now | plan | review
    val activeMode = remember(mainTab) { TimeBlockLifecycleEngine.normalizeMode(mainTab) }
    var timelineStyle by rememberSaveable(appState.activeTimeBlockingViewStyle) {
        mutableStateOf(appState.activeTimeBlockingViewStyle ?: "stream") // stream | grid | stack | cards | 3day | month | schedule
    }
    var categoryFilter by rememberSaveable { mutableStateOf("all") }
    var showCategoryFilterStrip by rememberSaveable { mutableStateOf(false) }

    // Search & filters
    var agendaQuery by rememberSaveable { mutableStateOf("") }
    var agendaStatus by rememberSaveable { mutableStateOf("all") }
    var backlogQuery by rememberSaveable { mutableStateOf("") }
    var showIdeasDrawer by rememberSaveable { mutableStateOf(false) }

    // Live device clock minutes (auto-ticks every 30s)
    var currentMinutes by remember { mutableIntStateOf(LocalTime.now().let { it.hour * 60 + it.minute }) }
    LaunchedEffect(Unit) {
        while (true) {
            currentMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
            delay(30_000L)
        }
    }

    // Modal & transient recovery states
    var editingBlock by remember { mutableStateOf<TimeBlockTask?>(null) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var createDefaultTime by remember { mutableStateOf("09:00") }
    var checkInTarget by remember { mutableStateOf<TimeBlockTask?>(null) }
    var deletedUndoBlock by remember { mutableStateOf<TimeBlockTask?>(null) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var showPastTimeDialog by rememberSaveable { mutableStateOf(false) }
    var editingPastLogId by rememberSaveable { mutableStateOf<String?>(null) }
    var pastLogOriginBlockId by rememberSaveable { mutableStateOf<String?>(null) }
    var showShutdownDialog by remember { mutableStateOf(false) }
    var showScheduleSettings by remember { mutableStateOf(false) }

    // Day-session journal sync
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
        mutableStateOf(tbState.settings.preferredCanvasMode ?: "wave") // wave | dial | grid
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
        TimeBlockingAnalytics.computeDayTimeSpentOverview(
            tbState = tbState,
            dateStr = selectedDate
        )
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
        TimeBlockingAnalytics.computeWeeklyTimeOverview(
            tbState = tbState,
            anchorDateStr = selectedDate
        )
    }
    val circadianConfig = appState.circadianConfig ?: CircadianConfig()
    val circadianStatus = remember(currentMinutes, circadianConfig) {
        CircadianSleepEngine.evaluateCircadianStatus(currentMinutes, circadianConfig)
    }
    val cognitiveLoad = remember(timelineTasks, selectedDate) {
        TimeBlockingAnalytics.evaluateCognitiveLoad(tasks = timelineTasks, dateStr = selectedDate)
    }
    val crossAppIdeas = remember(appState.roadmapGoals, appState.bookResources, appState.videoResources, appState.jr) {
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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Loading / Error / Recovery / Undo States
        if (isStateLoading && appState.timeBlocks == null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Text("Loading offline schedule state...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (stateLoadError != null || hierarchicalResult.isFailure) {
            val errMsg = stateLoadError ?: hierarchicalResult.exceptionOrNull()?.message ?: "Unable to render timeline state."
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text("Schedule Recovery Needed", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Text(errMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.retryLoadState() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Retry") }
                            OutlinedButton(
                                onClick = {
                                    selectedDate = today
                                    categoryFilter = "all"
                                    agendaQuery = ""
                                    backlogQuery = ""
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Reset View") }
                        }
                    }
                }
            }
        }

        if (deletedUndoBlock != null) {
            item {
                val undoTarget = deletedUndoBlock!!
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Removed '${undoTarget.title}'",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                viewModel.saveTimeBlock(undoTarget)
                                deletedUndoBlock = null
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Undo") }
                    }
                }
            }
        }

        // 1. Calm Header: Date Navigator + Live Clock + Schedule Window Settings + Quiet Summary
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { selectedDate = DateTimeUtils.addDays(selectedDate, -1) },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Day") }
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        DateTimeUtils.getDayLabel(selectedDate),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    if (selectedDate == today) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                            Text(
                                                "TODAY",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(selectedDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { selectedDate = DateTimeUtils.addDays(selectedDate, 1) },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Day") }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (selectedDate != today) {
                                OutlinedButton(
                                    onClick = { selectedDate = today },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Today", fontSize = 11.sp) }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        currentMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
                                        viewModel.showToast("Clock synced & timeline sorted")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Sync Clock", modifier = Modifier.size(13.dp))
                                    Text(
                                        DateTimeUtils.formatMinutesToTime(currentMinutes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showScheduleSettings = true },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = "Schedule Window & Tracking")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${metrics.completedTasks}/${metrics.scheduledTasks} blocks · ${metrics.completedHours}/${metrics.estimatedHours}h planned",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = isLowEnergy,
                                onClick = { viewModel.toggleLowEnergy() },
                                leadingIcon = { Icon(Icons.Default.BatterySaver, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                label = { Text(if (isLowEnergy) "Low-Energy ON" else "Low-Energy", fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            if (activeMode != TimeBlockingMode.REVIEW) {
                                FilterChip(
                                    selected = showCategoryFilterStrip || categoryFilter != "all",
                                    onClick = { showCategoryFilterStrip = !showCategoryFilterStrip },
                                    label = {
                                        Text(
                                            if (categoryFilter == "all") "Filter" else (categoryMap[categoryFilter]?.name ?: "Filtered"),
                                            fontSize = 11.sp
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. 3-Mode Information Architecture Switcher (Now | Plan | Review) & Collapsible Category Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TimeBlockingMode.entries.forEach { mode ->
                                val isSelected = activeMode == mode
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { mainTab = mode.id }
                                        .semantics {
                                            role = Role.Tab
                                            selected = isSelected
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        val modeSubtitle = when (activeMode) {
                            TimeBlockingMode.NOW -> "Now-first Practice Rail · One focal action at a time"
                            TimeBlockingMode.PLAN -> "Flexible Day Rail · Shape today without pressure"
                            TimeBlockingMode.REVIEW -> "Honest Review Ledger · Planned vs. what actually happened"
                        }
                        Text(
                            text = modeSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if ((showCategoryFilterStrip || categoryFilter != "all") && activeMode != TimeBlockingMode.REVIEW) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = categoryFilter == "all",
                            onClick = { categoryFilter = "all" },
                            label = { Text("All Categories", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        tbState.categories.filter { it.isArchived != true }.forEach { cat ->
                            FilterChip(
                                selected = categoryFilter == cat.id,
                                onClick = { categoryFilter = cat.id },
                                label = { Text("${cat.icon} ${cat.name}", fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Main Mode Body (Now | Plan | Review)
        when (activeMode) {
            TimeBlockingMode.NOW -> {
                val timeline = hierarchicalResult.getOrNull()
                if (timeline != null) {
                    item {
                        TimeBlockingNowSection(
                            timeline = timeline,
                            nowMinutes = currentMinutes,
                            appState = appState,
                            categoryMap = categoryMap,
                            categoryFilter = categoryFilter,
                            onClearCategoryFilter = { categoryFilter = "all" },
                            onToggleLowEnergy = { viewModel.toggleLowEnergy() },
                            onQuickCreate = { input ->
                                viewModel.quickCreateTimeBlock(input, currentMinutes)
                            },
                            onStartBlock = { blockId -> viewModel.startTimeBlock(blockId) },
                            onPauseBlock = { blockId -> viewModel.pauseTimeBlock(blockId) },
                            onResumeBlock = { blockId -> viewModel.resumeTimeBlock(blockId) },
                            onToggleComplete = { blockId -> viewModel.toggleCompleteTimeBlock(blockId) },
                            onSkipBlock = { blockId -> viewModel.skipTimeBlock(blockId) },
                            onRescheduleBlock = { blockId, target ->
                                val adjustedTarget = when (target) {
                                    is com.selfcarehero.nativeapp.domain.RescheduleTarget.NextFree -> target.copy(
                                        nowMinutes = currentMinutes,
                                        todayStr = today,
                                        startHour = tbState.settings.startHour,
                                        endHour = tbState.settings.endHour
                                    )
                                    is com.selfcarehero.nativeapp.domain.RescheduleTarget.Recover15m -> target.copy(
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
                            }
                        )
                    }
                }
            }

            TimeBlockingMode.PLAN -> {
                if (circadianConfig.enabled) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (circadianStatus.phase == CircadianPhase.CAFFEINE_CUTOFF) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "CIRCADIAN PHASE (${circadianStatus.currentTimeStr}) • ${circadianStatus.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(circadianStatus.recommendation, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                if (cognitiveLoad.ericssonCeilingExceeded || cognitiveLoad.lowBufferWarning) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, CairnStatusWarn)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "COGNITIVE LOAD GUARDRAIL · ${cognitiveLoad.deepWorkMinutes}m Deep Work · ${cognitiveLoad.bufferPercent}% Buffer",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CairnStatusWarn
                                )
                                cognitiveLoad.warnings.forEach { warn ->
                                    Text(warn, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                val timeline = hierarchicalResult.getOrNull()
                if (timeline != null) {
                    item {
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
                                    is com.selfcarehero.nativeapp.domain.RescheduleTarget.NextFree -> target.copy(
                                        nowMinutes = currentMinutes,
                                        todayStr = today,
                                        startHour = tbState.settings.startHour,
                                        endHour = tbState.settings.endHour
                                    )
                                    is com.selfcarehero.nativeapp.domain.RescheduleTarget.Recover15m -> target.copy(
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
                            visualViewsContent = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            "grid" to "Hourly Grid",
                                            "stream" to "Stream",
                                            "stack" to "Stack",
                                            "cards" to "Cards",
                                            "3day" to "3-Day",
                                            "month" to "Month",
                                            "schedule" to "Schedule"
                                        ).forEach { (id, label) ->
                                            FilterChip(
                                                selected = timelineStyle == id,
                                                onClick = { timelineStyle = id },
                                                label = { Text(label, fontSize = 11.sp) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }

                                    when (timelineStyle) {
                                        "grid" -> GoogleCalendarGridCompose(
                                            tasks = timelineTasks,
                                            selectedDate = selectedDate,
                                            isToday = selectedDate == today,
                                            currentMinutes = currentMinutes,
                                            startHour = tbState.settings.startHour,
                                            endHour = tbState.settings.endHour,
                                            categoryMap = categoryMap,
                                            onSelectTask = { checkInTarget = it },
                                            onEditTask = { editingBlock = it; showBlockDialog = true },
                                            onQuickCreateAtTime = { timeStr ->
                                                editingBlock = null
                                                createDefaultTime = timeStr
                                                showBlockDialog = true
                                            },
                                            onStartFocus = { viewModel.openFocusSession(it.id) }
                                        )
                                        "stream" -> SanctuarySectionCard(title = "CHRONO STREAM & FREE GAPS") {
                                            if (timelineTasks.isEmpty()) {
                                                Text("No blocks scheduled on timeline.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            timelineTasks.forEach { block ->
                                                TimeBlockRowCard(
                                                    block = block,
                                                    category = categoryMap[block.category],
                                                    onCheckIn = { checkInTarget = block },
                                                    onEdit = { editingBlock = block; showBlockDialog = true },
                                                    onFocus = { viewModel.openFocusSession(block.id) },
                                                    onAdjustMinutes = { delta ->
                                                        val nextDur = (block.estimatedDurationMinutes + delta).coerceIn(10, 360)
                                                        val nextEnd = DateTimeUtils.calculateEndTime(block.scheduledTime, nextDur)
                                                        viewModel.saveTimeBlock(block.copy(estimatedDurationMinutes = nextDur, plannedEndTime = nextEnd))
                                                    },
                                                    onSendToPool = {
                                                        viewModel.saveTimeBlock(block.copy(inTimeline = false, scheduledTime = "", plannedEndTime = null))
                                                    },
                                                    onDelete = { viewModel.deleteTimeBlock(block.id) }
                                                )
                                            }
                                            if (dayGaps.isNotEmpty()) {
                                                HorizontalDivider()
                                                Text("OPEN SLOTS (${dayGaps.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                dayGaps.take(5).forEach { gap ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                                            editingBlock = null
                                                            createDefaultTime = gap.startTime
                                                            showBlockDialog = true
                                                        }.padding(vertical = 8.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("${gap.startTime}–${gap.endTime} (${gap.durationMinutes}m free)", style = MaterialTheme.typography.bodySmall)
                                                        Text("+ Fill", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                        "3day", "month", "schedule" -> CalendarSubViewSection(
                                            subView = timelineStyle,
                                            selectedDate = selectedDate,
                                            tasks = tbState.tasks,
                                            categoryMap = categoryMap,
                                            agendaQuery = agendaQuery,
                                            agendaStatus = agendaStatus,
                                            onAgendaQueryChange = { agendaQuery = it },
                                            onAgendaStatusChange = { agendaStatus = it },
                                            onSelectDate = { selectedDate = it },
                                            onCheckIn = { checkInTarget = it }
                                        )
                                        else -> SanctuarySectionCard(title = if (timelineStyle == "stack") "PHONE STACK (${timelineTasks.size})" else "EXECUTION CARDS (${timelineTasks.size})") {
                                            if (timelineTasks.isEmpty()) {
                                                Text("Tap '+ Add Block' to add blocks to your day.", style = MaterialTheme.typography.bodySmall)
                                            } else {
                                                timelineTasks.forEach { block ->
                                                    TimeBlockRowCard(
                                                        block = block,
                                                        category = categoryMap[block.category],
                                                        onCheckIn = { checkInTarget = block },
                                                        onEdit = { editingBlock = block; showBlockDialog = true },
                                                        onFocus = { viewModel.openFocusSession(block.id) },
                                                        onAdjustMinutes = { delta ->
                                                            val nextDur = (block.estimatedDurationMinutes + delta).coerceIn(10, 360)
                                                            val nextEnd = DateTimeUtils.calculateEndTime(block.scheduledTime, nextDur)
                                                            viewModel.saveTimeBlock(block.copy(estimatedDurationMinutes = nextDur, plannedEndTime = nextEnd))
                                                        },
                                                        onSendToPool = {
                                                            viewModel.saveTimeBlock(block.copy(inTimeline = false, scheduledTime = "", plannedEndTime = null))
                                                        },
                                                        onDelete = { viewModel.deleteTimeBlock(block.id) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }

                item {
                    SanctuarySectionCard(
                        title = "PULLED IDEAS FROM GOALS & LIBRARY (${crossAppIdeas.size})",
                        actionLabel = if (showIdeasDrawer) "Hide Ideas" else "Pull Ideas",
                        onAction = { showIdeasDrawer = !showIdeasDrawer }
                    ) {
                        if (!showIdeasDrawer) {
                            Text(
                                text = "Pull quick time blocks directly from your Goals, Books, Videos, or Reflect notes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (crossAppIdeas.isEmpty()) {
                            Text("Add active Goals, Books, Videos, or Journal entries to pull quick blocks here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            crossAppIdeas.take(8).forEach { idea ->
                                IdeaPullRow("${idea.source.uppercase()}: ${idea.title}", idea.suggestedMinutes) {
                                    val slot = TimeBlockingEngine.findNextFreeSlot(connectedDayBlocks, idea.suggestedMinutes)?.first ?: "19:00"
                                    viewModel.saveTimeBlock(
                                        TimeBlockTask(
                                            id = "tb_${System.currentTimeMillis()}",
                                            title = idea.title,
                                            category = idea.suggestedCategory,
                                            estimatedDurationMinutes = idea.suggestedMinutes,
                                            actualDurationMinutes = idea.suggestedMinutes,
                                            scheduledTime = slot,
                                            plannedEndTime = DateTimeUtils.calculateEndTime(slot, idea.suggestedMinutes),
                                            date = selectedDate,
                                            inTimeline = true
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            TimeBlockingMode.REVIEW -> {
                item {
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
            onOpenCheckIn = { checkInTarget = it },
            onDeleteBlock = { removed ->
                deletedUndoBlock = removed
                viewModel.deleteTimeBlock(removed.id)
            },
            onDuplicateBlock = { blk -> viewModel.duplicateTimeBlock(blk.id, selectedDate) },
            onPauseOrRetirePlan = { id, action -> viewModel.pauseOrRetireTimeBlock(id, action) }
        )
    }

    if (checkInTarget != null) {
        EndOfBlockCheckInDialog(
            block = checkInTarget!!,
            onDismiss = { checkInTarget = null },
            onSubmit = { outcome, dur, act, notes, reason ->
                viewModel.completeTimeBlockWithCheckIn(checkInTarget!!.id, outcome, dur, act, notes, reason)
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
    val hourHeight = 62.dp
    val totalHeight = hourHeight * (endHour - startHour + 1)
    val density = LocalDensity.current
    val layoutBlocks = remember(tasks, selectedDate, startHour) {
        TimeBlockingEngine.computeGoogleCalendarGridBlocks(tasks, selectedDate, startHour)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("GOOGLE-STYLE HOURLY GRID", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${layoutBlocks.size} blocks • Tap slot to add", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(modifier = Modifier.fillMaxWidth().height(totalHeight)) {
                // Time Gutter
                Column(modifier = Modifier.width(46.dp)) {
                    for (h in startHour..endHour) {
                        val lbl = when {
                            h == 0 -> "12a"
                            h < 12 -> "${h}a"
                            h == 12 -> "12p"
                            else -> "${h - 12}p"
                        }
                        Box(modifier = Modifier.height(hourHeight).fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
                            Text(lbl, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 6.dp, top = 2.dp))
                        }
                    }
                }

                // Multi-column Interactive Canvas Area
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .height(totalHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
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
                    // Hour divider lines
                    for (h in startHour..endHour) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = hourHeight * (h - startHour))
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                        )
                    }

                    // Positioned Multi-Column Blocks
                    layoutBlocks.forEach { lb ->
                        val blockColor = parseHexColorOrNull(categoryMap[lb.task.category]?.hexColor)
                            ?: MaterialTheme.colorScheme.primary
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
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDone) blockColor.copy(alpha = 0.22f) else blockColor.copy(alpha = 0.86f),
                            border = BorderStroke(1.dp, blockColor)
                        ) {
                            val blockInkColor = if (isDone) {
                                MaterialTheme.colorScheme.onSurface
                            } else if (blockColor.luminance() > 0.45f) {
                                CairnInkLight
                            } else {
                                CairnPaperDarkInk
                            }
                            val blockActionMinSize = if (blockH >= 48.dp) 48.dp else 32.dp
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${lb.task.scheduledTime} ${lb.task.title}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = blockInkColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    if (blockH >= 46.dp) {
                                        Text(
                                            text = "${lb.task.estimatedDurationMinutes}m ${if (lb.task.hardAlarmEnabled == true) "🔥" else ""}",
                                            fontSize = 9.sp,
                                            color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else blockInkColor.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                                Row {
                                    IconButton(
                                        onClick = { onEditTask(lb.task) },
                                        modifier = Modifier.sizeIn(minWidth = blockActionMinSize, minHeight = blockActionMinSize)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit block ${lb.task.title}", tint = blockInkColor, modifier = Modifier.size(14.dp))
                                    }
                                    IconButton(
                                        onClick = { onStartFocus(lb.task) },
                                        modifier = Modifier.sizeIn(minWidth = blockActionMinSize, minHeight = blockActionMinSize)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Start focus on ${lb.task.title}", tint = blockInkColor, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Live NOW Indicator Bar
                    if (isToday && currentMinutes in (startHour * 60)..((endHour + 1) * 60)) {
                        val nowY = hourHeight * ((currentMinutes - startHour * 60) / 60f)
                        Row(
                            modifier = Modifier.fillMaxWidth().offset(y = nowY),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = CairnTimeAlertRed, shape = RoundedCornerShape(4.dp)) {
                                Text("NOW", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CairnPaperDarkInk, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                            Box(modifier = Modifier.weight(1f).height(2.dp).background(CairnTimeAlertRed))
                        }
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
    val pva = remember(block) { TimeBlockingEngine.computeTaskPlannedVsActual(block) }
    val isDone = block.completed || block.outcome == "completed"
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isDone) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${category?.icon ?: "📌"} ${block.scheduledTime}–${pva.plannedEndTime} • ${block.title}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                    )
                    Text("Planned ${pva.plannedDurationMinutes}m • Actual ${pva.actualDurationMinutes}m (${pva.differenceLabel})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (block.hardAlarmEnabled == true) {
                    Icon(Icons.Default.Alarm, contentDescription = "Hard Alarm", tint = CairnTimeAlertRed, modifier = Modifier.size(18.dp))
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = { onAdjustMinutes(-15) }) { Icon(Icons.Default.Remove, contentDescription = "-15m", modifier = Modifier.size(18.dp)) }
                IconButton(onClick = { onAdjustMinutes(15) }) { Icon(Icons.Default.Add, contentDescription = "+15m", modifier = Modifier.size(18.dp)) }
                OutlinedButton(
                    onClick = onFocus,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Focus", fontSize = 11.sp) }
                Button(
                    onClick = onCheckIn,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(if (isDone) "Update" else "Check In", fontSize = 11.sp)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp)) }
                OutlinedButton(
                    onClick = onSendToPool,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Pool", fontSize = 11.sp) }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp)) }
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
    when (subView) {
        "3day" -> {
            val days = listOf(selectedDate, DateTimeUtils.addDays(selectedDate, 1), DateTimeUtils.addDays(selectedDate, 2))
            SanctuarySectionCard(title = "3-DAY MULTI-COLUMN SCHEDULE") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    days.forEach { dStr ->
                        val dTasks = TimeBlockingEngine.sortTimeBlockTasksChronologically(tasks.filter { it.date == dStr && it.inTimeline })
                        Surface(
                            modifier = Modifier.weight(1f).clickable { onSelectDate(dStr) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (dStr == selectedDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(DateTimeUtils.getDayLabel(dStr), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                if (dTasks.isEmpty()) {
                                    Text("No blocks", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    dTasks.take(5).forEach { bt ->
                                        Text("${bt.scheduledTime} ${bt.title}", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        "week" -> {
            val anchor = LocalDate.parse(selectedDate)
            val monday = anchor.minusDays(((anchor.dayOfWeek.value - 1).toLong()))
            val weekDates = (0..6).map { monday.plusDays(it.toLong()) }
            val workload = remember(tasks, weekDates) { TimeBlockingEngine.computeWeekWorkload(tasks, weekDates) }
            SanctuarySectionCard(title = "WEEK WORKLOAD (${workload.totalWeekHours}h planned • ${workload.completedWeekHours}h done)") {
                if (workload.busiestDay != null) {
                    Text("Busiest: ${workload.busiestDay} • Overloaded days: ${workload.overloadedDayCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    workload.days.forEach { day ->
                        Surface(
                            modifier = Modifier.weight(1f).clickable { onSelectDate(day.date) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (day.date == selectedDate) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(day.dayName, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text("${day.totalHours}h", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("${day.completedCount}/${day.taskCount}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        "month" -> {
            val ym = YearMonth.from(LocalDate.parse(selectedDate))
            val daysInMonth = (1..ym.lengthOfMonth()).map { ym.atDay(it) }
            SanctuarySectionCard(title = "MONTH GRID • ${ym.month.name} ${ym.year}") {
                daysInMonth.chunked(7).forEach { weekRow ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        weekRow.forEach { date ->
                            val dIso = date.toString()
                            val count = tasks.count { it.date == dIso && it.inTimeline }
                            Surface(
                                modifier = Modifier.weight(1f).clickable { onSelectDate(dIso) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (dIso == selectedDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(modifier = Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${date.dayOfMonth}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (dIso == selectedDate) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                    Text(if (count > 0) "${count}b" else "·", fontSize = 9.sp, color = if (dIso == selectedDate) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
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
                        FilterChip(selected = agendaStatus == st, onClick = { onAgendaStatusChange(st) }, label = { Text(st, fontSize = 11.sp) })
                    }
                }
                agenda.take(15).forEach { bt ->
                    val catIcon = categoryMap[bt.category]?.icon ?: "📌"
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onCheckIn(bt) }.padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("$catIcon ${bt.date} ${bt.scheduledTime} • ${bt.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text("${bt.estimatedDurationMinutes}m", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        else -> {
            val dayList = TimeBlockingEngine.sortTimeBlockTasksChronologically(tasks.filter { it.date == selectedDate && it.inTimeline })
            SanctuarySectionCard(title = "DAY AGENDA (${dayList.size})") {
                dayList.forEach { bt ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onCheckIn(bt) }.padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${bt.scheduledTime} • ${bt.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("${bt.estimatedDurationMinutes}m", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeBlockingWeeklyHeatmapCard(tasks: List<TimeBlockTask>, selectedDate: String) {
    val anchor = LocalDate.parse(selectedDate)
    val weekDays = (6 downTo 0).map { anchor.minusDays(it.toLong()).toString() }
    val hours = listOf(6, 8, 10, 12, 14, 16, 18, 20, 22)

    SanctuarySectionCard(title = "7-DAY INTENSITY HEATMAP (06:00–22:00)") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Spacer(Modifier.width(34.dp))
            weekDays.forEach { d ->
                Text(DateTimeUtils.getDayLabel(d).take(3), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
        }
        hours.forEach { h ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${h}h", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(34.dp))
                weekDays.forEach { dStr ->
                    val mins = tasks.filter { t ->
                        t.date == dStr && t.inTimeline && (t.scheduledTime.substringBefore(":").toIntOrNull() in h..(h + 1))
                    }.sumOf { it.estimatedDurationMinutes }
                    val alpha = when {
                        mins >= 60 -> 0.95f
                        mins >= 30 -> 0.6f
                        mins > 0 -> 0.3f
                        else -> 0.08f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (mins > 0) Text("${mins}", fontSize = 8.sp, color = if (alpha > 0.5f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
fun MetricMiniPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun IdeaPullRow(title: String, minutes: Int, onAutoSchedule: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = { onAutoSchedule(title) }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
            Text("Schedule ${minutes}m", fontSize = 11.sp)
        }
    }
}
