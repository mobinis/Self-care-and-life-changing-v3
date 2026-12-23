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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.AlmanacTab
import com.selfcarehero.nativeapp.domain.EmotionalWeather
import com.selfcarehero.nativeapp.domain.SanctuaryDepthEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingAlmanacEngine
import com.selfcarehero.nativeapp.domain.ToolkitTab
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addCustomCategory
import com.selfcarehero.nativeapp.ui.archiveCustomCategory
import com.selfcarehero.nativeapp.ui.completeTimeBlockWithCheckIn
import com.selfcarehero.nativeapp.ui.consumePendingCreateTimeBlockSlot
import com.selfcarehero.nativeapp.ui.copyDayPlan
import com.selfcarehero.nativeapp.ui.deleteTimeBlock
import com.selfcarehero.nativeapp.ui.deleteUnplannedTimeLog
import com.selfcarehero.nativeapp.ui.duplicateTimeBlock
import com.selfcarehero.nativeapp.ui.extendPersistedTimer
import com.selfcarehero.nativeapp.ui.finishPersistedTimer
import com.selfcarehero.nativeapp.ui.openEveningShutdown
import com.selfcarehero.nativeapp.ui.openFocusSession
import com.selfcarehero.nativeapp.ui.openLifeToolkit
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
import com.selfcarehero.nativeapp.ui.savePastTimeLog
import com.selfcarehero.nativeapp.ui.saveTimeBlock
import com.selfcarehero.nativeapp.ui.skipTimeBlock
import com.selfcarehero.nativeapp.ui.splitConsecutiveRange
import com.selfcarehero.nativeapp.ui.splitTimeBlock
import com.selfcarehero.nativeapp.ui.startFieldbookStepMode
import com.selfcarehero.nativeapp.ui.startPersistedTimer
import com.selfcarehero.nativeapp.ui.startTimeBlock
import com.selfcarehero.nativeapp.ui.switchBlockScopeVariant
import com.selfcarehero.nativeapp.ui.syncWholeSessionDayNote
import com.selfcarehero.nativeapp.ui.toggleCompleteTimeBlock
import com.selfcarehero.nativeapp.ui.updateTimeBlockingSettings
import com.selfcarehero.nativeapp.ui.components.BoundIsolatedHostSlotSection
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnListRow
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatusDot
import com.selfcarehero.nativeapp.ui.components.CairnStatusTone
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CairnTextButton
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.time.LocalTime
import java.time.YearMonth
import kotlin.math.max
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
    var today by remember { mutableStateOf(DateTimeUtils.todayStr()) }
    var selectedDate by rememberSaveable { mutableStateOf(today) }
    var mainTab by rememberSaveable { mutableStateOf("today") }
    val activeTab = remember(mainTab) { TimeBlockingAlmanacEngine.normalizeTab(mainTab) }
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
            val freshToday = DateTimeUtils.todayStr()
            if (freshToday != today) {
                if (selectedDate == today) {
                    selectedDate = freshToday
                }
                today = freshToday
            }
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
    val circadianConfig = appState.circadianConfig ?: CircadianConfig()
    val isLowEnergy = appState.lowEnergyMode || appState.mvdModeEnabled == true

    // Active-view-only projections: compute expensive day/review models only for the visible tab
    val dateTasks = remember(tbState.tasks, selectedDate, categoryFilter, activeTab) {
        if (activeTab == AlmanacTab.TODAY || activeTab == AlmanacTab.REVIEW) {
            val raw = tbState.tasks.filter {
                it.date == selectedDate && (categoryFilter == "all" || it.category == categoryFilter)
            }
            TimeBlockingEngine.sortTimeBlockTasksChronologically(raw)
        } else {
            emptyList()
        }
    }
    val timelineTasks = remember(dateTasks) { dateTasks.filter { it.inTimeline } }
    val pendingCheckIns = remember(timelineTasks, selectedDate, today, currentMinutes, activeTab) {
        if (activeTab == AlmanacTab.TODAY || activeTab == AlmanacTab.REVIEW) {
            timelineTasks.filter { t ->
                if (t.checkInStatus == "resolved") return@filter false
                val startM = DateTimeUtils.parseTimeMinutes(t.scheduledTime.ifBlank { "09:00" })
                val endM = t.plannedEndTime?.takeIf { it.isNotBlank() }?.let { DateTimeUtils.parseTimeMinutes(it) }
                    ?: (startM + max(15, t.estimatedDurationMinutes))
                if (selectedDate == today) currentMinutes >= endM else selectedDate < today
            }
        } else {
            emptyList()
        }
    }
    val inboxTasks = remember(tbState.tasks) {
        tbState.tasks.filter { !it.inTimeline && !it.completed && it.status != "skipped" }
    }
    val almanacRhythm = remember(tbState.tasks, selectedDate, tbState.settings, circadianConfig, activeTab) {
        if (activeTab == AlmanacTab.TODAY) {
            TimeBlockingAlmanacEngine.computeDayRhythm(
                tasks = tbState.tasks,
                dateStr = selectedDate,
                settings = tbState.settings,
                circadianConfig = circadianConfig
            )
        } else {
            null
        }
    }
    val hierarchicalError = remember(tbState.tasks, categoryFilter, selectedDate, currentMinutes, today, isLowEnergy, tbState.settings, activeTab) {
        if (activeTab != AlmanacTab.TODAY) return@remember null
        val filteredAllTasks = if (categoryFilter == "all") tbState.tasks else tbState.tasks.filter { it.category == categoryFilter }
        runCatching {
            TimeBlockLifecycleEngine.buildHierarchicalDayTimeline(
                tasks = filteredAllTasks,
                selectedDate = selectedDate,
                todayStr = today,
                nowMinutes = if (selectedDate == today) currentMinutes else DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
                lowEnergyMode = isLowEnergy,
                settings = tbState.settings
            )
        }.exceptionOrNull()?.message
    }
    val dayOverview = remember(tbState, selectedDate, activeTab) {
        if (activeTab == AlmanacTab.REVIEW) {
            TimeBlockingAnalytics.computeDayTimeSpentOverview(tbState = tbState, dateStr = selectedDate)
        } else {
            null
        }
    }
    val allocationSegments = remember(tbState, selectedDate, circadianConfig, activeTab) {
        if (activeTab == AlmanacTab.REVIEW) {
            TimeBlockingAnalytics.buildDayAllocationSegments(
                tbState = tbState,
                dateStr = selectedDate,
                wakeTime = circadianConfig.wakeTimeStr,
                bedTime = circadianConfig.bedTimeStr
            )
        } else {
            null
        }
    }
    val weeklyOverview = remember(tbState, selectedDate, activeTab) {
        if (activeTab == AlmanacTab.REVIEW) {
            TimeBlockingAnalytics.computeWeeklyTimeOverview(tbState = tbState, anchorDateStr = selectedDate)
        } else {
            null
        }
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
            item(key = "timeblocking_owner_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Execution view · Owned by Plan",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    CairnTextButton(
                        onClick = { onNavigate(SanctuaryRoute.PLAN) }
                    ) {
                        Text("Open Plan", maxLines = 1)
                    }
                }
            }

            item(key = "almanac_header") {
                AlmanacHeaderCard(
                    selectedDate = selectedDate,
                    today = today,
                    activeTab = activeTab,
                    nowMinutes = currentMinutes,
                    circadianConfig = circadianConfig,
                    onShiftDate = { delta ->
                        selectedDate = runCatching {
                            java.time.LocalDate.parse(selectedDate).plusDays(delta.toLong()).toString()
                        }.getOrDefault(today)
                    },
                    onJumpToday = { selectedDate = today },
                    onOpenSettings = { showScheduleSettings = true },
                    onOpenAddBlock = openCreateBlockModal
                )
            }

            item(key = "synced_rhythm_strip") {
                val syncedWeather = remember(appState.userSettings, today) {
                    SanctuaryDepthEngine.readPersistedWeather(appState, today)
                }
                val season = remember(currentMinutes) {
                    SanctuaryDepthEngine.resolveDaySeason(currentMinutes / 60)
                }
                val openTodayLoops = remember(appState.timeBlocks, today) {
                    appState.timeBlocks.orEmpty().count { it.date == today && !it.completed }
                }
                val wPal = style.categoryPalette(syncedWeather.categoryKey)
                val weatherGlyph = when (syncedWeather) {
                    EmotionalWeather.SUNNY -> CairnIcons.Sun
                    EmotionalWeather.BREEZY -> CairnIcons.Wind
                    EmotionalWeather.CLOUDY -> CairnIcons.Compass
                    EmotionalWeather.RAINY -> CairnIcons.CloudRain
                    EmotionalWeather.TENDER -> CairnIcons.Heart
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(style.cardCorner),
                    color = wPal.soft,
                    border = BorderStroke(1.dp, wPal.border),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = weatherGlyph,
                                    contentDescription = null,
                                    tint = wPal.main,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = "${syncedWeather.label} · ${season.title}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = style.displayFontFamily
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = wPal.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            if (openTodayLoops > 0) {
                                                append("$openTodayLoops open loop${if (openTodayLoops == 1) "" else "s"} today")
                                            } else {
                                                append("Today loops clear")
                                            }
                                            if (syncedWeather.suggestLowEnergy) {
                                                append(" · pace gently")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = wPal.ink.copy(alpha = 0.80f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (SanctuaryDepthEngine.hasWeatherCheckInToday(appState, today)) {
                                CairnTagBadge(
                                    text = "Synced",
                                    tint = wPal.ink,
                                    background = style.surface.copy(alpha = 0.72f),
                                    border = wPal.border
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnSecondaryButton(
                                onClick = { viewModel.openLifeToolkit(ToolkitTab.DUMP) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(CairnIcons.Sparkles, contentDescription = null, tint = wPal.main, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Life Toolkit", style = MaterialTheme.typography.labelMedium)
                            }
                            CairnSecondaryButton(
                                onClick = { viewModel.openEveningShutdown() },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(CairnIcons.Moon, contentDescription = null, tint = style.text2, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Close Day", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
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

            if (stateLoadError != null || hierarchicalError != null) {
                val errMsg = stateLoadError ?: hierarchicalError ?: "Unable to render timeline state."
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

            when (activeTab) {
                AlmanacTab.TODAY -> {
                    if (pendingCheckIns.isNotEmpty()) {
                        item(key = "pending_check_ins_strip") {
                            CairnCard(borderColor = style.warn.copy(alpha = 0.45f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Check-ins ready",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    CairnStatusDot(
                                        label = "${pendingCheckIns.size} pending",
                                        tone = CairnStatusTone.WARN
                                    )
                                }
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    val visible = pendingCheckIns.take(3)
                                    visible.forEachIndexed { idx, pendingBlk ->
                                        CairnListRow(
                                            title = pendingBlk.title,
                                            subtitle = "${pendingBlk.scheduledTime} · Planned ${pendingBlk.estimatedDurationMinutes}m${if (pendingBlk.hardAlarmEnabled == true) " · Hard alarm" else ""}",
                                            showDivider = idx < visible.lastIndex,
                                            trailing = {
                                                CairnPrimaryButton(
                                                    onClick = { checkInTarget = pendingBlk },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text("Check In", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val activeRhythm = almanacRhythm ?: TimeBlockingAlmanacEngine.computeDayRhythm(
                        tasks = tbState.tasks,
                        dateStr = selectedDate,
                        settings = tbState.settings,
                        circadianConfig = circadianConfig
                    )
                    item(key = "almanac_today") {
                        AlmanacTodayTabContent(
                            selectedDate = selectedDate,
                            today = today,
                            nowMinutes = currentMinutes,
                            allTasks = tbState.tasks,
                            inboxTasks = inboxTasks,
                            rhythm = activeRhythm,
                            settings = tbState.settings,
                            circadianConfig = circadianConfig,
                            isLowEnergy = isLowEnergy,
                            activeTimer = appState.activeTimeBlockTimer,
                            onToggleLowEnergy = { viewModel.toggleLowEnergy() },
                            onStartTimer = { block ->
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
                            onPauseTimer = { viewModel.pausePersistedTimer() },
                            onResumeTimer = { viewModel.resumePersistedTimer() },
                            onExtendTimer = { mins -> viewModel.extendPersistedTimer(mins) },
                            onFinishTimer = { viewModel.finishPersistedTimer() },
                            onOpenFullTimer = { viewModel.openFocusSession(appState.activeTimeBlockTimer?.linkedBlockId) },
                            onToggleComplete = { blockId -> viewModel.toggleCompleteTimeBlock(blockId) },
                            onResizeBlock = { id, newDur -> viewModel.resizeTimeBlock(id, newDur) },
                            onRescheduleBlock = { id, target -> viewModel.rescheduleTimeBlock(id, target) },
                            onSplitBlock = { id -> viewModel.splitTimeBlock(id) },
                            onSwitchVariant = { id, v -> viewModel.switchBlockScopeVariant(id, v) },
                            onEditBlock = { editingBlock = it; showBlockDialog = true },
                            onDeleteBlock = { blk ->
                                deletedUndoBlock = blk
                                viewModel.deleteTimeBlock(blk.id)
                            },
                            onQuickCreate = { input -> viewModel.quickCreateTimeBlock(input, currentMinutes) },
                            onOpenInboxTab = { mainTab = AlmanacTab.INBOX.id },
                            onOpenFieldbookGuide = { guideId, blockId -> viewModel.startFieldbookStepMode(guideId, blockId) },
                            onOpenCheckIn = { checkInTarget = it }
                        )
                    }

                    item(key = "today_quick_planning_tools") {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnSecondaryButton(
                                onClick = { showSplitDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(CairnIcons.Layers, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Split range", style = MaterialTheme.typography.labelMedium)
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    editingPastLogId = null
                                    pastLogOriginBlockId = null
                                    showPastTimeDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Log unplanned", style = MaterialTheme.typography.labelMedium)
                            }
                            CairnSecondaryButton(
                                onClick = { showShutdownDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(CairnIcons.Moon, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Day shutdown", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                AlmanacTab.WEEK -> {
                    item(key = "almanac_week") {
                        AlmanacWeekTabContent(
                            selectedDate = selectedDate,
                            today = today,
                            allTasks = tbState.tasks,
                            settings = tbState.settings,
                            circadianConfig = circadianConfig,
                            onSelectDayAndOpenToday = { iso ->
                                selectedDate = iso
                                mainTab = AlmanacTab.TODAY.id
                            },
                            onCreateOnDate = { iso ->
                                selectedDate = iso
                                editingBlock = null
                                createDefaultTime = "09:00"
                                showBlockDialog = true
                            },
                            onCopyPreviousDay = { src, dst -> viewModel.copyDayPlan(src, dst) }
                        )
                    }
                }

                AlmanacTab.MONTH -> {
                    item(key = "almanac_month") {
                        AlmanacMonthTabContent(
                            selectedDate = selectedDate,
                            today = today,
                            allTasks = tbState.tasks,
                            unplannedLogs = appState.unplannedTimeLogs.orEmpty(),
                            onSelectDate = { selectedDate = it },
                            onJumpToday = { iso ->
                                selectedDate = iso
                                mainTab = AlmanacTab.TODAY.id
                            },
                            onJumpWeek = { iso ->
                                selectedDate = iso
                                mainTab = AlmanacTab.WEEK.id
                            },
                            onCreateOnDate = { iso ->
                                selectedDate = iso
                                editingBlock = null
                                createDefaultTime = "09:00"
                                showBlockDialog = true
                            },
                            onToggleComplete = { id -> viewModel.toggleCompleteTimeBlock(id) }
                        )
                    }
                }

                AlmanacTab.INBOX -> {
                    item(key = "almanac_inbox") {
                        AlmanacInboxTabContent(
                            inboxTasks = inboxTasks,
                            allTasks = tbState.tasks,
                            selectedDate = selectedDate,
                            today = today,
                            nowMinutes = currentMinutes,
                            settings = tbState.settings,
                            circadianConfig = circadianConfig,
                            onQuickAddInbox = { input -> viewModel.quickCreateTimeBlock(input, currentMinutes) },
                            onScheduleTask = { id, date, time ->
                                viewModel.rescheduleTimeBlock(id, RescheduleTarget.Time(dateStr = date, startTime = time))
                            },
                            onEditTask = { editingBlock = it; showBlockDialog = true },
                            onDeleteTask = { blk ->
                                deletedUndoBlock = blk
                                viewModel.deleteTimeBlock(blk.id)
                            }
                        )
                    }
                }

                AlmanacTab.REVIEW -> {
                    item(key = "tb_review_ledger") {
                        val activeDayOverview = dayOverview ?: TimeBlockingAnalytics.computeDayTimeSpentOverview(tbState = tbState, dateStr = selectedDate)
                        val activeWeeklyOverview = weeklyOverview ?: TimeBlockingAnalytics.computeWeeklyTimeOverview(tbState = tbState, anchorDateStr = selectedDate)
                        val activeAllocation = allocationSegments ?: TimeBlockingAnalytics.buildDayAllocationSegments(
                            tbState = tbState,
                            dateStr = selectedDate,
                            wakeTime = circadianConfig.wakeTimeStr,
                            bedTime = circadianConfig.bedTimeStr
                        )
                        TimeBlockingReviewTabSection(
                            selectedDate = selectedDate,
                            tbState = tbState,
                            dayOverview = activeDayOverview,
                            weeklyOverview = activeWeeklyOverview,
                            pendingCheckIns = pendingCheckIns,
                            allocationSegments = activeAllocation,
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
                                mainTab = AlmanacTab.TODAY.id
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
                                mainTab = AlmanacTab.WEEK.id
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

        // Bottom-anchored 5-tab Almanac switcher (Ink & Ember)
        val inboxBadgeCount = remember(tbState.tasks) {
            tbState.tasks.count { !it.inTimeline && !it.completed && it.status != "skipped" }
        }
        AlmanacBottomTabBar(
            activeTab = activeTab,
            inboxCount = inboxBadgeCount,
            onSelectTab = { mainTab = it.id }
        )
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
            SanctuarySectionCard(
                title = "3-Day Multi-Column Schedule",
                categoryKey = "deep-work",
                icon = CairnIcons.Calendar
            ) {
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
            SanctuarySectionCard(
                title = "Week Workload (${workload.totalWeekHours}h planned · ${workload.completedWeekHours}h done)",
                categoryKey = "systems",
                icon = CairnIcons.BarChart3
            ) {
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
                                Text("${day.completedCount}/${day.taskCount}", fontSize = 10.sp, fontFamily = CairnMonoFamily, color = style.text2)
                            }
                        }
                    }
                }
            }
        }
        "month" -> {
            val ym = YearMonth.from(DateTimeUtils.parseDateISO(selectedDate))
            val daysInMonth = (1..ym.lengthOfMonth()).map { ym.atDay(it) }
            val monthLabel = ym.month.name.lowercase().replaceFirstChar { it.uppercase() }
            SanctuarySectionCard(
                title = "Month Grid · $monthLabel ${ym.year}",
                categoryKey = "learning",
                icon = CairnIcons.CalendarCheck
            ) {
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
                                        fontSize = 10.sp,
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
            SanctuarySectionCard(
                title = "Chronological Schedule (${agenda.size})",
                categoryKey = "deep-work",
                icon = CairnIcons.Clock
            ) {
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
            SanctuarySectionCard(
                title = "Day Agenda (${dayList.size})",
                categoryKey = "health",
                icon = CairnIcons.Target
            ) {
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
fun MetricMiniPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    categoryKey: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val style = LocalSanctuaryStyle.current
    val pal = categoryKey?.let { style.categoryPalette(it) }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(style.controlCorner),
        color = pal?.soft ?: style.surfaceSunken,
        border = BorderStroke(1.dp, pal?.border ?: style.line),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = pal?.main ?: style.emberText,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = pal?.ink?.copy(alpha = 0.78f) ?: style.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                fontWeight = FontWeight.SemiBold,
                color = pal?.ink ?: style.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
