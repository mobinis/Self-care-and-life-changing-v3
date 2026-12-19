package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.AllocationSegment
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.CrossAppBlockIdea
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DayTimeSpentOverview
import com.selfcarehero.nativeapp.domain.DerivedBlockStateInfo
import com.selfcarehero.nativeapp.domain.HierarchicalDayTimeline
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.TimeBlockingState
import com.selfcarehero.nativeapp.domain.TimelineAgendaEntry
import com.selfcarehero.nativeapp.domain.UnifiedAgendaAndHorizonEngine
import com.selfcarehero.nativeapp.domain.UnplannedTimeLog
import com.selfcarehero.nativeapp.domain.WeeklyTimeOverview
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSegmentBar
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull
import kotlinx.coroutines.delay
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeBlockingNowSection(
    timeline: HierarchicalDayTimeline,
    nowMinutes: Int,
    appState: AppState,
    categoryMap: Map<String, CategoryTag>,
    categoryFilter: String,
    onClearCategoryFilter: () -> Unit,
    onToggleLowEnergy: () -> Unit,
    onQuickCreate: (QuickCreateBlockInput) -> Unit,
    onStartBlock: (String) -> Unit,
    onPauseBlock: (String) -> Unit,
    onResumeBlock: (String) -> Unit,
    onToggleComplete: (String) -> Unit,
    onSkipBlock: (String) -> Unit,
    onRescheduleBlock: (String, RescheduleTarget) -> Unit,
    onStartFocus: (TimeBlockTask) -> Unit,
    onEditBlock: (TimeBlockTask) -> Unit,
    onOpenCreateNew: () -> Unit,
    onOpenUnplannedLog: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenReview: () -> Unit = {},
    onOpenPastLogForBlock: (TimeBlockTask) -> Unit = {},
    activeTimer: ActiveTimeBlockTimerSession? = null,
    onStartPersistedTimer: (blockId: String?, title: String, targetMinutes: Int, variant: String?) -> Unit = { _, _, _, _ -> },
    onPauseTimer: () -> Unit = {},
    onResumeTimer: () -> Unit = {},
    onFinishTimer: () -> Unit = {},
    onExtendTimer: (Int) -> Unit = {},
    onStartRestTimer: (String, Int) -> Unit = { _, _ -> },
    onResumeWorkFromRest: () -> Unit = {},
    onOpenFullTimer: () -> Unit = {},
    onDismissTimerRecovered: () -> Unit = {},
    onCreateRecoveryAdaptation: (blockId: String, useMinVariant: Boolean) -> Unit = { _, _ -> },
    onPauseOrRetirePlan: (blockId: String, action: String) -> Unit = { _, _ -> },
    onJumpToToday: () -> Unit = {},
    onOpenFieldbookGuide: ((guideId: String, blockId: String) -> Unit)? = null
) {
    val todayStr = remember { DateTimeUtils.todayStr() }
    val tbSettings = appState.timeBlockingSettings ?: com.selfcarehero.nativeapp.domain.TimeBlockingSettings()
    var liveEpochMs by remember { mutableStateOf(System.currentTimeMillis()) }
    val isTimerRunning = activeTimer != null && activeTimer.phase != "paused" && activeTimer.phase != "ended"
    LaunchedEffect(isTimerRunning, activeTimer?.sessionId) {
        if (isTimerRunning) {
            while (true) {
                liveEpochMs = System.currentTimeMillis()
                delay(1_000L)
            }
        } else {
            liveEpochMs = System.currentTimeMillis()
        }
    }

    val unifiedState = remember(timeline, activeTimer, nowMinutes, liveEpochMs, categoryMap) {
        UnifiedAgendaAndHorizonEngine.buildUnifiedAgendaState(
            timeline = timeline,
            activeTimer = activeTimer,
            nowMinutes = nowMinutes,
            nowEpochMs = liveEpochMs,
            categoryMap = categoryMap
        )
    }

    UnifiedAgendaNowContent(
        state = unifiedState,
        todayStr = todayStr,
        nowMinutes = nowMinutes,
        startHour = tbSettings.startHour,
        endHour = tbSettings.endHour,
        onToggleLowEnergy = onToggleLowEnergy,
        onJumpToToday = onJumpToToday,
        onStartBlock = onStartBlock,
        onPauseBlock = onPauseBlock,
        onResumeBlock = onResumeBlock,
        onToggleComplete = onToggleComplete,
        onRescheduleBlock = onRescheduleBlock,
        onStartFocus = onStartFocus,
        onPauseTimer = onPauseTimer,
        onResumeTimer = onResumeTimer,
        onOpenFullTimer = onOpenFullTimer,
        onQuickCreate = onQuickCreate,
        onEditBlock = onEditBlock,
        onOpenCreateModal = onOpenCreateNew,
        onOpenPastLog = onOpenUnplannedLog,
        onOpenPlan = onOpenPlan,
        onOpenFieldbookGuide = onOpenFieldbookGuide
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeBlockingPlanSection(
    timeline: HierarchicalDayTimeline,
    appState: AppState,
    categoryMap: Map<String, CategoryTag>,
    categoryFilter: String,
    backlogQuery: String,
    onBacklogQueryChange: (String) -> Unit,
    onClearCategoryFilter: () -> Unit,
    onStartBlock: (String) -> Unit,
    onPauseBlock: (String) -> Unit,
    onResumeBlock: (String) -> Unit,
    onToggleComplete: (String) -> Unit,
    onSkipBlock: (String) -> Unit,
    onRescheduleBlock: (String, RescheduleTarget) -> Unit,
    onStartFocus: (TimeBlockTask) -> Unit,
    onEditBlock: (TimeBlockTask) -> Unit,
    onCreateAtSlot: (String) -> Unit,
    onOpenCreateNew: () -> Unit,
    onOpenSplitRange: () -> Unit,
    selectedCanvas: String = "wave",
    onSelectCanvas: (String) -> Unit = {},
    waveDialProjection: TimeBlockLifecycleEngine.WaveDialDayProjection? = null,
    ambientGradientEnabled: Boolean = true,
    onJumpToDate: (String) -> Unit = {},
    onCopyDayPlan: (String, String) -> Unit = { _, _ -> },
    onResizeBlock: (String, Int) -> Unit = { _, _ -> },
    onDuplicateBlock: (String) -> Unit = {},
    onCombineAdjacent: (String, String) -> Unit = { _, _ -> },
    onSwitchVariant: (String, String) -> Unit = { _, _ -> },
    onPauseOrRetirePlan: (String, String) -> Unit = { _, _ -> },
    onSplitBlock: (String) -> Unit = {},
    onAutoSlotToSky: (String) -> Unit = {},
    circadianConfig: com.selfcarehero.nativeapp.domain.CircadianConfig = com.selfcarehero.nativeapp.domain.CircadianConfig(),
    circadianFitPct: Int = 100,
    scheduleStartHour: Int = 6,
    scheduleEndHour: Int = 22,
    nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
    onJumpToNow: () -> Unit = {},
    onQuickCreateFlexible: (String, Int) -> Unit = { _, _ -> },
    onOpenSettings: () -> Unit = {},
    crossAppIdeas: List<CrossAppBlockIdea> = emptyList(),
    onScheduleCrossAppIdea: (CrossAppBlockIdea) -> Unit = {}
) {
    val todayStr = remember { DateTimeUtils.todayStr() }
    val tomorrowStr = remember(todayStr) { DateTimeUtils.getTomorrowStr(todayStr) }
    val allTasks = remember(appState) {
        TimeBlockingEngine.syncTimeBlockingFromAppState(appState).tasks
    }
    val effectiveSettings = remember(appState.timeBlockingSettings, scheduleStartHour, scheduleEndHour) {
        (appState.timeBlockingSettings ?: com.selfcarehero.nativeapp.domain.TimeBlockingSettings()).copy(
            startHour = scheduleStartHour,
            endHour = scheduleEndHour
        )
    }

    val horizonState = remember(
        allTasks,
        timeline.selectedDate,
        todayStr,
        nowMinutes,
        effectiveSettings,
        circadianConfig,
        categoryMap
    ) {
        UnifiedAgendaAndHorizonEngine.buildHorizonPlanState(
            allTasks = allTasks,
            selectedDate = timeline.selectedDate,
            todayStr = todayStr,
            nowMinutes = nowMinutes,
            settings = effectiveSettings,
            circadianConfig = circadianConfig,
            categoryMap = categoryMap
        )
    }

    HorizonPlanContent(
        horizon = horizonState,
        todayStr = todayStr,
        tomorrowStr = tomorrowStr,
        nowMinutes = nowMinutes,
        allTasks = allTasks,
        onSelectDate = onJumpToDate,
        onJumpToNow = onJumpToNow,
        onStartFocus = onStartFocus,
        onEditBlock = onEditBlock,
        onCreateAtSlot = onCreateAtSlot,
        onQuickCreateFlexible = onQuickCreateFlexible,
        onPlaceFlexibleInNextSlot = { taskId ->
            onRescheduleBlock(
                taskId,
                RescheduleTarget.NextFree(
                    dateStr = timeline.selectedDate,
                    nowMinutes = nowMinutes,
                    todayStr = todayStr,
                    startHour = scheduleStartHour,
                    endHour = scheduleEndHour
                )
            )
        },
        onCopyDayPlan = onCopyDayPlan,
        onOpenSplitRange = onOpenSplitRange,
        onOpenSettings = onOpenSettings,
        crossAppIdeas = crossAppIdeas,
        onScheduleCrossAppIdea = onScheduleCrossAppIdea
    )
}

@Composable
fun CanonicalStatePill(derived: DerivedBlockStateInfo) {
    val style = LocalSanctuaryStyle.current
    val (bg, fg, icon) = when {
        derived.canonicalState == CanonicalBlockState.ACTIVE ->
            Triple(style.emberSoft, style.emberText, CairnIcons.Play)
        derived.canonicalState == CanonicalBlockState.COMPLETED ->
            Triple(style.okSoft, style.ok, CairnIcons.Check)
        derived.canonicalState == CanonicalBlockState.MISSED ->
            Triple(style.warnSoft, CairnStatusWarn, CairnIcons.AlertTriangle)
        derived.isPaused ->
            Triple(style.warnSoft, CairnStatusWarn, CairnIcons.Pause)
        derived.canonicalState == CanonicalBlockState.SKIPPED ->
            Triple(style.surfaceSunken, style.text2, CairnIcons.SkipNext)
        derived.canonicalState == CanonicalBlockState.UNSCHEDULED ->
            Triple(style.surfaceSunken, style.text2, CairnIcons.Clock)
        else ->
            Triple(style.surfaceSunken, style.text, CairnIcons.Clock)
    }

    Surface(
        shape = RoundedCornerShape(style.smallCorner),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f)),
        tonalElevation = 0.dp,
        modifier = Modifier.semantics { stateDescription = derived.stateLabel }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
            Text(
                text = derived.stateLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HierarchicalTimelineBlockCard(
    entry: TimelineAgendaEntry,
    category: CategoryTag?,
    linkedSystemName: String?,
    onStartBlock: (String) -> Unit,
    onPauseBlock: (String) -> Unit,
    onResumeBlock: (String) -> Unit,
    onToggleComplete: (String) -> Unit,
    onSkipBlock: (String) -> Unit,
    onRescheduleOffset30: () -> Unit,
    onStartFocus: () -> Unit,
    onEditBlock: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val block = entry.block
    val derived = entry.derived
    val energyBadge = TimeBlockingEngine.getEnergyBadge(block.tags.orEmpty(), block.category)
    val borderColor = when {
        derived.canonicalState == CanonicalBlockState.ACTIVE -> style.ember
        derived.canonicalState == CanonicalBlockState.MISSED -> CairnStatusWarn
        else -> style.lineStrong
    }

    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surfaceSunken,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) {
                contentDescription = "${block.title}, ${derived.stateLabel}, ${derived.timeRangeLabel}, ${derived.durationMinutes} minutes"
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CanonicalStatePill(derived = derived)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${derived.timeRangeLabel} · ${derived.durationMinutes}m",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    if (block.hardAlarmEnabled == true) {
                        Icon(CairnIcons.Bell, contentDescription = "Hard alarm enabled", tint = style.emberText, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = CairnIcons.forEmojiOrKey(category?.icon ?: "tag"),
                    contentDescription = null,
                    tint = style.emberText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }

            Text(
                text = "${energyBadge.label} · ${category?.name ?: block.category}" +
                    if (linkedSystemName != null) " · $linkedSystemName" else "",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when {
                    derived.isPaused -> {
                        CairnPrimaryButton(
                            onClick = { onResumeBlock(block.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Resume", style = MaterialTheme.typography.labelSmall) }
                    }
                    derived.canonicalState == CanonicalBlockState.ACTIVE -> {
                        CairnPrimaryButton(
                            onClick = { onToggleComplete(block.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Finish", style = MaterialTheme.typography.labelSmall) }
                        CairnSecondaryButton(
                            onClick = { onPauseBlock(block.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Pause", style = MaterialTheme.typography.labelSmall) }
                    }
                    else -> {
                        CairnSecondaryButton(
                            onClick = { onStartBlock(block.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Start", style = MaterialTheme.typography.labelSmall) }
                        CairnSecondaryButton(
                            onClick = { onToggleComplete(block.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Finish", style = MaterialTheme.typography.labelSmall) }
                    }
                }
                CairnSecondaryButton(
                    onClick = onStartFocus,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Focus", style = MaterialTheme.typography.labelSmall) }
                CairnSecondaryButton(
                    onClick = onRescheduleOffset30,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Move +30m", style = MaterialTheme.typography.labelSmall) }
                CairnSecondaryButton(
                    onClick = { onSkipBlock(block.id) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Let go", style = MaterialTheme.typography.labelSmall) }
                CairnSecondaryButton(
                    onClick = onEditBlock,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Edit", style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeBlockingReviewTabSection(
    selectedDate: String,
    tbState: TimeBlockingState,
    dayOverview: DayTimeSpentOverview,
    weeklyOverview: WeeklyTimeOverview,
    pendingCheckIns: List<TimeBlockTask>,
    allocationSegments: List<AllocationSegment>,
    dayNoteDraft: String,
    onDayNoteDraftChange: (String) -> Unit,
    onSaveDayNote: () -> Unit,
    onOpenUnplannedLog: () -> Unit,
    onOpenCheckIn: (TimeBlockTask) -> Unit,
    onOpenShutdown: () -> Unit,
    onUpdateSettings: (TimeBlockingSettings) -> Unit,
    onAddCategory: (name: String, icon: String, hex: String) -> Unit,
    onRenameCategory: (id: String, name: String) -> Unit,
    onArchiveCategory: (id: String, archived: Boolean) -> Unit,
    onJumpToNowDate: (String) -> Unit,
    appState: AppState = AppState(),
    onEditPastLog: (UnplannedTimeLog) -> Unit = {},
    onDeletePastLog: (String) -> Unit = {},
    onJumpToPlanDate: (String) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    var reviewScope by rememberSaveable { mutableStateOf("day") } // day | week
    var selectedSegment by remember(selectedDate) { mutableStateOf<AllocationSegment?>(null) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }
    var newCatIcon by remember { mutableStateOf("✨") }
    var renamingCatId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var confirmDeleteLogId by remember(selectedDate) { mutableStateOf<String?>(null) }

    val dayPastLogs = remember(tbState.unplannedTimeLogs, selectedDate) {
        TimeBlockLifecycleEngine.normalizePastTimeLogs(
            tbState.unplannedTimeLogs.filter { it.date == selectedDate },
            todayStr = selectedDate
        )
    }
    val reviewInsights = remember(tbState.tasks, tbState.unplannedTimeLogs, selectedDate) {
        TimeBlockingAnalytics.computeReviewInsightsSummary(
            tasks = tbState.tasks,
            pastLogs = tbState.unplannedTimeLogs,
            dateStr = selectedDate
        )
    }
    val categoryMap = remember(tbState.categories) { tbState.categories.associateBy { it.id } }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        // Day Summary vs Week & 28-Day Patterns Toggle (consolidated under Review)
        CairnSegmentBar(
            items = listOf("day" to "Day Summary", "week" to "Week & 28-Day Patterns"),
            selectedValue = reviewScope,
            onSelect = { reviewScope = it }
        )

        if (reviewScope == "week") {
            TimeBlockingWeekTabSection(
                selectedDate = selectedDate,
                weeklyOverview = weeklyOverview,
                onJumpToTodayDate = onJumpToNowDate
            )
        } else {
            // 0. Honest Review Ledger: What Actually Happened Today
            SanctuarySectionCard(
                title = "Honest Review Ledger",
                subtitle = "What actually happened across your planned and unplanned blocks",
                categoryKey = "rest",
                icon = CairnIcons.Clock,
                actionLabel = "Plan Tomorrow",
                onAction = { onJumpToPlanDate(DateTimeUtils.addDays(selectedDate, 1)) }
            ) {
                Text(
                    text = "Planned ${formatMinsShort(dayOverview.plannedMinutes)} · Logged ${formatMinsShort(dayOverview.totalMinutesSpent)} total (${formatMinsShort(dayOverview.unplannedMinutesDeduplicated)} unplanned net).",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                // Extended state breakdown + exact vs approximate log counts (zero single productivity score, zero shame styling)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "completed" to "Completed",
                        "partial" to "Partial",
                        "missed" to "Missed",
                        "paused" to "Paused",
                        "interrupted" to "Interrupted",
                        "recovered" to "Recovered",
                        "cancelled" to "Cancelled",
                        "flexible" to "Flexible",
                        "retired" to "Retired"
                    ).forEach { (key, lbl) ->
                        val count = reviewInsights.stateCounts[key] ?: 0
                        if (count > 0) {
                            CairnTagBadge(text = "$lbl: $count")
                        }
                    }
                }
                Text(
                    text = "Past log precision: ${reviewInsights.exactLogsCount} exact · ${reviewInsights.approximateLogsCount} approximate",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text2
                )

                CairnPrimaryButton(
                    onClick = onOpenUnplannedLog,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Log past time")
                }

                if (reviewInsights.frictionPatterns.isNotEmpty() ||
                    reviewInsights.recoveryDecisions.isNotEmpty() ||
                    reviewInsights.nextAdjustments.isNotEmpty() ||
                    reviewInsights.energyPairs.isNotEmpty()
                ) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Text(
                        text = "Patterns, Recovery & Energy Check-Ins",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    if (reviewInsights.frictionPatterns.isNotEmpty()) {
                        val topFric = reviewInsights.frictionPatterns.take(4).joinToString(" · ") { "${it.tag} (${it.count}×)" }
                        Text("Top friction: $topFric", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                    if (reviewInsights.recoveryDecisions.isNotEmpty()) {
                        reviewInsights.recoveryDecisions.take(3).forEach { dec ->
                            Text("Recovery: $dec", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                        }
                    }
                    if (reviewInsights.nextAdjustments.isNotEmpty()) {
                        reviewInsights.nextAdjustments.take(3).forEach { adj ->
                            Text("Next adjustment: $adj", style = MaterialTheme.typography.labelSmall, color = style.text)
                        }
                    }
                    if (reviewInsights.energyPairs.isNotEmpty()) {
                        reviewInsights.energyPairs.take(3).forEach { pair ->
                            Text(
                                text = "Energy (${pair.title}): ${pair.before} -> ${pair.after}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }
                }

                if (dayPastLogs.isEmpty()) {
                    Text(
                        text = "No past-time or unscheduled logs recorded for ${DateTimeUtils.getDayLabel(selectedDate)} yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                } else {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Text(
                        text = "Past & Unscheduled Logs (${dayPastLogs.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    dayPastLogs.forEach { log ->
                        val windowLabel = TimeBlockLifecycleEngine.formatPastTimeWindowLabel(log)
                        val linkInfo = TimeBlockLifecycleEngine.resolvePastTimeLinkStatus(
                            log = log,
                            blocks = tbState.tasks,
                            tasks = appState.connectedTasks.orEmpty(),
                            nodes = appState.nodes
                        )
                        val cat = categoryMap[log.category]
                        val outcomeText = log.outcome?.let { TimeBlockLifecycleEngine.formatPastTimeOutcomeLabel(it) }
                        val partialSuffix = log.partialCompletionPercent?.let { " ($it%)" } ?: ""
                        val cardBorderColor = if (log.hasConflictWithPlanned == true || linkInfo.isOrphaned) {
                            style.warn
                        } else {
                            style.lineStrong
                        }

                        CairnSunkenBox(borderColor = cardBorderColor) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = CairnIcons.forEmojiOrKey(cat?.icon ?: "tag"),
                                        contentDescription = null,
                                        tint = style.emberText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "$windowLabel · ${cat?.name ?: log.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${log.durationMinutes}m",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.emberText
                                )
                            }

                            Text(
                                text = log.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )

                            val metaParts = buildList {
                                add(linkInfo.displayLabel)
                                if (outcomeText != null) add("$outcomeText$partialSuffix")
                                if (log.interrupted == true) add("Interrupted")
                            }
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (linkInfo.isOrphaned) style.warn else style.text2
                            )

                            if (!log.whatWasDone.isNullOrBlank()) {
                                Text(
                                    text = "Did: ${log.whatWasDone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text
                                )
                            }

                            val frictionLabels = log.frictionTags.orEmpty().map { tag ->
                                TimeBlockLifecycleEngine.DEFAULT_FRICTION_TAGS.firstOrNull { it.first == tag }?.second ?: tag
                            }
                            if (frictionLabels.isNotEmpty() || !log.frictionReason.isNullOrBlank()) {
                                val frictionLine = buildList {
                                    if (frictionLabels.isNotEmpty()) add(frictionLabels.joinToString(", "))
                                    if (!log.frictionReason.isNullOrBlank()) add(log.frictionReason)
                                }.joinToString(" — ")
                                Text(
                                    text = "Friction: $frictionLine",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }

                            if (!log.nextAdjustment.isNullOrBlank()) {
                                Text(
                                    text = "Next adjustment: ${log.nextAdjustment}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.emberText
                                )
                            }

                            if (!log.notes.isNullOrBlank()) {
                                Text(
                                    text = log.notes,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }

                            if (log.hasConflictWithPlanned == true) {
                                Text(
                                    text = log.conflictDetails?.takeIf { it.isNotBlank() } ?: "Overlaps a planned block window.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.warn
                                )
                            }

                            val edits = log.editHistory.orEmpty()
                            if (edits.isNotEmpty()) {
                                Text(
                                    text = "Edited ${edits.size}× · Latest: ${edits.last().summary}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }

                            if (confirmDeleteLogId == log.id) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    CairnSecondaryButton(
                                        onClick = { confirmDeleteLogId = null },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Keep", style = MaterialTheme.typography.labelSmall) }
                                    CairnPrimaryButton(
                                        onClick = {
                                            confirmDeleteLogId = null
                                            onDeletePastLog(log.id)
                                        },
                                        containerColor = style.danger,
                                        contentColor = style.onPrimary,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Confirm Delete", style = MaterialTheme.typography.labelSmall) }
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    CairnSecondaryButton(
                                        onClick = { onEditPastLog(log) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(CairnIcons.Edit3, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit log", style = MaterialTheme.typography.labelSmall)
                                    }
                                    CairnSecondaryButton(
                                        onClick = { confirmDeleteLogId = log.id },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(CairnIcons.Trash2, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                if (pendingCheckIns.isNotEmpty()) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Text(
                        text = "${pendingCheckIns.size} finished block(s) awaiting check-in:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    pendingCheckIns.take(4).forEach { pending ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${pending.scheduledTime} · ${pending.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            CairnSecondaryButton(
                                onClick = { onOpenCheckIn(pending) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("Check In", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }

            // 1. Where Your Day Went (24h Allocation Strip)
            val approxLogs = dayPastLogs.filter {
                it.timePrecision == "approximate" || !TimeBlockLifecycleEngine.isValidHHMM(it.startTime)
            }
            SanctuarySectionCard(
                title = "Where Your Day Went (24h Allocation)",
                subtitle = "Sleep, focused blocks, unscheduled time, and open margins",
                categoryKey = "deep-work",
                icon = CairnIcons.Gauge
            ) {
                Text(
                    "Tap any band to inspect how sleep, scheduled blocks, unplanned logs, and open windows divide the 24h day.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    allocationSegments.forEachIndexed { idx, seg ->
                        val segColor = when (seg.kind) {
                            "sleep" -> style.lineStrong
                            "free" -> style.surfaceSunken
                            else -> parseHexColorOrNull(seg.color) ?: style.ember
                        }
                        Box(
                            modifier = Modifier
                                .weight(max(1, seg.minutes).toFloat())
                                .heightIn(min = 48.dp)
                                .clickable { selectedSegment = seg },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = if (idx == 0) style.smallCorner else 0.dp,
                                            bottomStart = if (idx == 0) style.smallCorner else 0.dp,
                                            topEnd = if (idx == allocationSegments.lastIndex) style.smallCorner else 0.dp,
                                            bottomEnd = if (idx == allocationSegments.lastIndex) style.smallCorner else 0.dp
                                        )
                                    )
                                    .background(segColor)
                            )
                        }
                    }
                }
                if (approxLogs.isNotEmpty()) {
                    val approxTotalMins = approxLogs.sumOf { it.durationMinutes }
                    Text(
                        text = "${approxLogs.size} approximate past log(s) (${formatMinsShort(approxTotalMins)}) count toward daily totals without pinning fake times to the 24h clock bar.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                selectedSegment?.let { seg ->
                    CairnSunkenBox(borderColor = style.lineStrong) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(seg.label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text)
                                Text(
                                    "${seg.startTime}–${seg.endTime} (${seg.kind})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.text2
                                )
                            }
                            Text(
                                "${seg.minutes}m (${"%.1f".format(java.util.Locale.US, seg.percentOfDay)}%)",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text
                            )
                        }
                    }
                }
            }

            // 2. Planned vs Actual Time + Overlap-safe Notice
            SanctuarySectionCard(
                title = "Planned vs Actual Time",
                subtitle = "Overlap-safe reflection without productivity guilt",
                categoryKey = "systems",
                icon = CairnIcons.BarChart3
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricMiniPill("Planned", formatMinsShort(dayOverview.plannedMinutes), Modifier.weight(1f), categoryKey = "systems", icon = CairnIcons.Calendar)
                    MetricMiniPill("Actual", formatMinsShort(dayOverview.actualPlannedMinutes), Modifier.weight(1f), categoryKey = "deep-work", icon = CairnIcons.CheckCircle2)
                    MetricMiniPill("Unplanned", formatMinsShort(dayOverview.unplannedMinutesDeduplicated), Modifier.weight(1f), categoryKey = "joy", icon = CairnIcons.Sparkles)
                    MetricMiniPill("Total", formatMinsShort(dayOverview.totalMinutesSpent), Modifier.weight(1f), categoryKey = "health", icon = CairnIcons.Clock)
                }

                val maxScale = max(60, max(dayOverview.plannedMinutes, dayOverview.totalMinutesSpent)).toFloat()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ComparisonBarRow("Planned", dayOverview.plannedMinutes, maxScale, style.lineStrong)
                    ComparisonBarRow("Actual Blocks", dayOverview.actualPlannedMinutes, maxScale, style.primary)
                    if (dayOverview.unplannedMinutesDeduplicated > 0) {
                        ComparisonBarRow("Unplanned Net", dayOverview.unplannedMinutesDeduplicated, maxScale, style.ember)
                    }
                }

                if (dayOverview.unplannedMinutesRaw > dayOverview.unplannedMinutesDeduplicated) {
                    val deducted = dayOverview.unplannedMinutesRaw - dayOverview.unplannedMinutesDeduplicated
                    Surface(
                        shape = RoundedCornerShape(style.smallCorner),
                        color = style.warnSoft,
                        border = BorderStroke(1.dp, style.warn.copy(alpha = 0.45f)),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(CairnIcons.AlertTriangle, contentDescription = null, modifier = Modifier.size(16.dp), tint = style.warn)
                            Text(
                                "Overlap-safe deduplication removed ${deducted}m of unplanned time that overlapped completed blocks.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text
                            )
                        }
                    }
                }
            }

            // 3. Category Breakdown Donut + Top Categories + Block Variance Log
            SanctuarySectionCard(
                title = "Category Breakdown & Block Log",
                categoryKey = "learning",
                icon = CairnIcons.LayoutGrid
            ) {
                if (dayOverview.categoryBreakdown.isEmpty()) {
                    Text("No scheduled or logged blocks on this day yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                } else {
                    val slices = dayOverview.categoryBreakdown.filter { it.totalSpentMinutes > 0 || it.plannedMinutes > 0 }.take(6)
                    val totalForDonut = max(1, slices.sumOf { if (it.totalSpentMinutes > 0) it.totalSpentMinutes else it.plannedMinutes })
                    val fallbackPrimary = style.ember
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(modifier = Modifier.size(92.dp)) {
                            var startDeg = -90f
                            slices.forEach { cat ->
                                val value = (if (cat.totalSpentMinutes > 0) cat.totalSpentMinutes else cat.plannedMinutes).toFloat()
                                val sweep = (value / totalForDonut.toFloat()) * 360f
                                val col = parseHexColorOrNull(cat.color) ?: fallbackPrimary
                                drawArc(
                                    color = col,
                                    startAngle = startDeg,
                                    sweepAngle = max(2f, sweep - 2f),
                                    useCenter = false,
                                    style = Stroke(width = 18f, cap = StrokeCap.Butt)
                                )
                                startDeg += sweep
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            slices.forEach { cat ->
                                val mins = if (cat.totalSpentMinutes > 0) cat.totalSpentMinutes else cat.plannedMinutes
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColorOrNull(cat.color) ?: style.ember)
                                        )
                                        Text("${cat.icon} ${cat.name}", style = MaterialTheme.typography.labelSmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        "${formatMinsShort(mins)} (${cat.sharePercent}%)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                }
                            }
                        }
                    }
                }

                if (dayOverview.blockVariances.isNotEmpty()) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Text(
                        text = "Block-by-Block Variance",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    dayOverview.blockVariances.take(10).forEach { row ->
                        val varLabel = when {
                            !row.isCompleted -> row.outcome
                            row.varianceMinutes > 0 -> "+${row.varianceMinutes}m over"
                            row.varianceMinutes < 0 -> "${row.varianceMinutes}m under"
                            else -> "exact"
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${row.scheduledTime} ${row.title}", style = MaterialTheme.typography.bodySmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(
                                "${row.actualMinutes}/${row.plannedMinutes}m ($varLabel)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = if (row.isCompleted) style.ok else style.text2
                            )
                        }
                    }
                }
            }

            // 4. How Completion Tracks Time + Inline Category Manager
            SanctuarySectionCard(
                title = "Tracking & Categories",
                categoryKey = "systems",
                icon = CairnIcons.SlidersHorizontal,
                actionLabel = if (showCategoryManager) "Hide Categories" else "Manage Categories",
                onAction = { showCategoryManager = !showCategoryManager }
            ) {
                Text("How block completion captures time:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "ask_minutes" to "Ask actual minutes",
                        "auto_planned" to "Use planned time",
                        "timer" to "Focus timer tracks"
                    ).forEach { (prefId, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = tbState.settings.trackingPreference == prefId,
                            onClick = { onUpdateSettings(tbState.settings.copy(trackingPreference = prefId)) },
                            isEmberHighlight = true
                        )
                    }
                }

                if (showCategoryManager) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = newCatIcon,
                            onValueChange = { newCatIcon = it.take(4) },
                            label = { Text("Icon") },
                            singleLine = true,
                            modifier = Modifier.weight(0.28f)
                        )
                        OutlinedTextField(
                            value = newCatName,
                            onValueChange = { newCatName = it },
                            label = { Text("New category name") },
                            singleLine = true,
                            modifier = Modifier.weight(0.72f)
                        )
                    }
                    CairnPrimaryButton(
                        onClick = {
                            if (newCatName.isNotBlank()) {
                                onAddCategory(newCatName.trim(), newCatIcon.ifBlank { "✨" }, "#E4572E")
                                newCatName = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Custom Category")
                    }

                    tbState.categories.forEach { cat ->
                        if (renamingCatId == cat.id) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = renameDraft,
                                    onValueChange = { renameDraft = it },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                CairnPrimaryButton(onClick = {
                                    if (renameDraft.isNotBlank()) {
                                        onRenameCategory(cat.id, renameDraft.trim())
                                    }
                                    renamingCatId = null
                                }) { Text("Save", style = MaterialTheme.typography.labelSmall) }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${cat.icon} ${cat.name}" + if (cat.isArchived == true) " (archived)" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (cat.isCustom == true) {
                                        IconButton(onClick = {
                                            renamingCatId = cat.id
                                            renameDraft = cat.name
                                        }) {
                                            Icon(CairnIcons.Edit3, contentDescription = "Rename Category", tint = style.text2, modifier = Modifier.size(16.dp))
                                        }
                                        CairnSecondaryButton(
                                            onClick = { onArchiveCategory(cat.id, cat.isArchived != true) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) { Text(if (cat.isArchived == true) "Restore" else "Archive", fontSize = 10.sp) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Day Reflection & Evening Shutdown
            SanctuarySectionCard(
                title = "Day Reflection & Evening Shutdown",
                categoryKey = "rest",
                icon = CairnIcons.Moon,
                actionLabel = "Save Note",
                onAction = onSaveDayNote
            ) {
                OutlinedTextField(
                    value = dayNoteDraft,
                    onValueChange = onDayNoteDraftChange,
                    placeholder = { Text("What worked today? What created friction? Syncs with Reflect journal") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                CairnSecondaryButton(
                    onClick = onOpenShutdown,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Moon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Run Evening Shutdown & Rollover")
                }
            }
        }
    }
}

@Composable
fun TimeBlockingWeekTabSection(
    selectedDate: String,
    weeklyOverview: WeeklyTimeOverview,
    onJumpToTodayDate: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var inspectedCellDate by remember { mutableStateOf(selectedDate) }
    val inspectedCell = weeklyOverview.heatmapDays.firstOrNull { it.date == inspectedCellDate }
    val maxDayTotal = max(60, weeklyOverview.weekDays.maxOfOrNull { max(it.plannedMinutes, it.totalMinutesSpent) } ?: 60)

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        SanctuarySectionCard(
            title = "Weekly Overview (${weeklyOverview.startDate} – ${weeklyOverview.endDate})",
            categoryKey = "deep-work",
            icon = CairnIcons.BarChart3
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniPill("Week Total", formatMinsShort(weeklyOverview.totalMinutesSpent), Modifier.weight(1f), categoryKey = "deep-work", icon = CairnIcons.Clock)
                MetricMiniPill("Daily Avg", formatMinsShort(weeklyOverview.avgMinutesPerDay), Modifier.weight(1f), categoryKey = "systems", icon = CairnIcons.Activity)
                MetricMiniPill("Peak Day", weeklyOverview.mostFocusedDay?.takeLast(5) ?: "—", Modifier.weight(1f), categoryKey = "joy", icon = CairnIcons.Sparkles)
            }

            // 7-day bar chart
            Row(
                modifier = Modifier.fillMaxWidth().height(130.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                weeklyOverview.weekDays.forEach { day ->
                    val actualH = (day.actualCompletedMinutes.toFloat() / maxDayTotal.toFloat()).coerceIn(0f, 1f)
                    val unplannedH = (day.unplannedMinutes.toFloat() / maxDayTotal.toFloat()).coerceIn(0f, 1f - actualH)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable { onJumpToTodayDate(day.date) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            formatMinsShort(day.totalMinutesSpent),
                            fontSize = 10.sp,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(86.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .background(style.surfaceSunken),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (unplannedH > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((86f * unplannedH).dp)
                                            .background(style.ember)
                                    )
                                }
                                if (actualH > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((86f * actualH).dp)
                                            .background(style.primary)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(day.dayShort, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = style.text2)
                    }
                }
            }

            if (weeklyOverview.categoryBreakdown.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = style.line)
                Text(
                    text = "Weekly Time by Category",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                weeklyOverview.categoryBreakdown.take(6).forEach { cat ->
                    val valMins = if (cat.totalSpentMinutes > 0) cat.totalSpentMinutes else cat.plannedMinutes
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${cat.icon} ${cat.name}", style = MaterialTheme.typography.bodySmall, color = style.text)
                        Text(
                            "${formatMinsShort(valMins)} (${cat.sharePercent}%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                }
            }
        }

        // Interactive 28-Day Heatmap (Ember 5-step intensity ramp matching Preview)
        SanctuarySectionCard(
            title = "28-Day Consistency Heatmap",
            subtitle = "Tap a day to inspect logged hours and jump straight to its agenda",
            categoryKey = "health",
            icon = CairnIcons.Flame
        ) {
            Text(
                "Tap any day to inspect hours and jump straight into that day's agenda.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                weeklyOverview.heatmapDays.chunked(7).forEach { rowDays ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowDays.forEach { cell ->
                            val bg = style.heatColor(cell.level)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable { inspectedCellDate = cell.date },
                                shape = RoundedCornerShape(style.smallCorner),
                                color = bg,
                                border = if (cell.date == inspectedCellDate) BorderStroke(1.5.dp, style.primary) else BorderStroke(1.dp, style.line),
                                tonalElevation = 0.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        cell.date.takeLast(2),
                                        fontSize = 10.sp,
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (cell.level >= 3) style.onEmber else style.text2
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (inspectedCell != null) {
                CairnSunkenBox(borderColor = style.lineStrong) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                inspectedCell.date,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text
                            )
                            Text(
                                "Spent ${formatMinsShort(inspectedCell.totalMinutesSpent)} · Planned ${formatMinsShort(inspectedCell.plannedMinutes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        CairnPrimaryButton(
                            onClick = { onJumpToTodayDate(inspectedCell.date) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Open Day in Now", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeBlockingScheduleSettingsDialog(
    settings: TimeBlockingSettings,
    onDismiss: () -> Unit,
    onSave: (TimeBlockingSettings) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var startHour by remember { mutableIntStateOf(settings.startHour) }
    var endHour by remember { mutableIntStateOf(settings.endHour) }
    var slotInterval by remember { mutableIntStateOf(settings.slotInterval) }
    var trackingPref by remember { mutableStateOf(settings.trackingPreference) }
    var morningLabel by remember { mutableStateOf(settings.chapterLabels?.get("morning") ?: "Morning") }
    var afternoonLabel by remember { mutableStateOf(settings.chapterLabels?.get("afternoon") ?: "Afternoon") }
    var eveningLabel by remember { mutableStateOf(settings.chapterLabels?.get("evening") ?: "Evening") }
    var preferredCanvas by remember { mutableStateOf(settings.preferredCanvasMode ?: "wave") }
    var ambientGradientEnabled by remember { mutableStateOf(settings.ambientGradientEnabled != false) }
    var shortRestMins by remember { mutableIntStateOf(settings.shortRestMinutes ?: 5) }
    var longRestMins by remember { mutableIntStateOf(settings.longRestMinutes ?: 15) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Schedule Window, Chapters & Timer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = style.text)

                Text("Day Start Hour (${startHour}:00)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 6, 7, 8, 9).forEach { h ->
                        CairnSelectChip(label = "${h}:00", selected = startHour == h, onClick = { startHour = h }, isEmberHighlight = true)
                    }
                }

                Text("Day End Hour (${endHour}:00)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(20, 21, 22, 23, 24).forEach { h ->
                        CairnSelectChip(label = "${h}:00", selected = endHour == h, onClick = { endHour = h }, isEmberHighlight = true)
                    }
                }

                Text("Timeline Slot Interval", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30 to "30-min slots", 60 to "60-min slots").forEach { (mins, lbl) ->
                        CairnSelectChip(label = lbl, selected = slotInterval == mins, onClick = { slotInterval = mins }, modifier = Modifier.weight(1f))
                    }
                }

                Text("Completion Time Tracking", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ask_minutes" to "Ask minutes", "auto_planned" to "Use planned", "timer" to "Focus timer").forEach { (k, lbl) ->
                        CairnSelectChip(label = lbl, selected = trackingPref == k, onClick = { trackingPref = k })
                    }
                }

                Text("Default Plan Canvas", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("wave" to "Wave Horizon", "dial" to "Radial Dial").forEach { (id, lbl) ->
                        CairnSelectChip(label = lbl, selected = preferredCanvas == id, onClick = { preferredCanvas = id }, modifier = Modifier.weight(1f))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ambient Day-Light Wash", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text("Visual only — non-diagnostic, stays legible if turned off.", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                    CairnSwitch(checked = ambientGradientEnabled, onCheckedChange = { ambientGradientEnabled = it })
                }

                Text("Custom Day Chapter Labels", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                OutlinedTextField(value = morningLabel, onValueChange = { morningLabel = it }, label = { Text("First Chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = afternoonLabel, onValueChange = { afternoonLabel = it }, label = { Text("Middle Chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = eveningLabel, onValueChange = { eveningLabel = it }, label = { Text("Late Chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Default Rest Intervals (Short / Long)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5 to 15, 10 to 20).forEach { (sr, lr) ->
                        CairnSelectChip(
                            label = "${sr}m / ${lr}m",
                            selected = shortRestMins == sr && longRestMins == lr,
                            onClick = { shortRestMins = sr; longRestMins = lr },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            onSave(
                                settings.copy(
                                    startHour = startHour,
                                    endHour = max(startHour + 2, endHour),
                                    slotInterval = slotInterval,
                                    trackingPreference = trackingPref,
                                    chapterLabels = mapOf(
                                        "morning" to morningLabel.trim().ifBlank { "Morning" },
                                        "afternoon" to afternoonLabel.trim().ifBlank { "Afternoon" },
                                        "evening" to eveningLabel.trim().ifBlank { "Evening" }
                                    ),
                                    preferredCanvasMode = preferredCanvas,
                                    ambientGradientEnabled = ambientGradientEnabled,
                                    shortRestMinutes = shortRestMins,
                                    longRestMinutes = longRestMins
                                )
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    minutes: Int,
    maxScale: Float,
    color: Color
) {
    val style = LocalSanctuaryStyle.current
    val ratio = (minutes.toFloat() / maxScale).coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = style.text2, modifier = Modifier.width(86.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(style.surfaceSunken)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
        Text(
            formatMinsShort(minutes),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            modifier = Modifier.width(46.dp)
        )
    }
}

private fun formatMinsShort(mins: Int): String {
    if (mins <= 0) return "0m"
    val h = mins / 60
    val m = mins % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}
