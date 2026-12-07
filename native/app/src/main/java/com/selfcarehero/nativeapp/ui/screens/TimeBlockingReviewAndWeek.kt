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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.AllocationSegment
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CalmRecoveryChoiceId
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DayTimeSpentOverview
import com.selfcarehero.nativeapp.domain.DerivedBlockStateInfo
import com.selfcarehero.nativeapp.domain.HierarchicalDayTimeline
import com.selfcarehero.nativeapp.domain.NowPrimaryActionKind
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.TimeBlockingState
import com.selfcarehero.nativeapp.domain.TimelineAgendaEntry
import com.selfcarehero.nativeapp.domain.UnplannedTimeLog
import com.selfcarehero.nativeapp.domain.WeeklyTimeOverview
import com.selfcarehero.nativeapp.ui.theme.CairnEmberLight
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.CairnTimeAlertRed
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
    onPauseOrRetirePlan: (blockId: String, action: String) -> Unit = { _, _ -> }
) {
    val systemMap = remember(appState.systems) { appState.systems.orEmpty().associateBy { it.id } }
    val essentialIds = remember(appState.lowEnergyEssentialIds, appState.mvdEssentialTaskIds) {
        (appState.lowEnergyEssentialIds.orEmpty() + appState.mvdEssentialTaskIds.orEmpty()).toSet()
    }

    var quickTitle by rememberSaveable { mutableStateOf("") }
    var quickDuration by rememberSaveable { mutableIntStateOf(25) }
    var quickPlacement by rememberSaveable { mutableStateOf("next_free") }
    var quickError by remember { mutableStateOf<String?>(null) }
    var showQuickOptions by rememberSaveable { mutableStateOf(false) }

    var showFocalDetails by rememberSaveable { mutableStateOf(false) }
    var showAllRecovery by rememberSaveable { mutableStateOf(false) }

    val focal = timeline.focalBlock
    val primaryAction = remember(focal, categoryFilter) {
        TimeBlockLifecycleEngine.deriveNowPrimaryAction(
            focal = focal,
            hasCategoryFilter = categoryFilter != "all"
        )
    }

    val activeSession = activeTimer?.takeIf { it.phase != "ended" }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeSession?.sessionId, activeSession?.phase) {
        if (activeSession != null) {
            while (true) {
                nowEpochMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // -1. Persisted Work/Rest Timer Banner (survives restart/process death; distinct from OS alarms)
        if (activeSession != null) {
            val timerSnap = remember(activeSession, nowEpochMs) {
                TimeBlockTimerEngine.computeSnapshot(activeSession, nowEpochMs)
            }
            SanctuarySectionCard(
                title = "ACTIVE INTERVAL TIMER · ${timerSnap.phaseLabel.uppercase()}",
                actionLabel = "Full Controls",
                onAction = onOpenFullTimer
            ) {
                if (activeSession.recoveredFromRestart) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, CairnStatusWarn),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recovered persisted timer cleanly after restart.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onDismissTimerRecovered,
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("Got it", fontSize = 11.sp) }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeSession.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Work ${timerSnap.formattedWork} · Paused ${timerSnap.formattedPaused} · Rest ${timerSnap.formattedRest} · Total ${timerSnap.formattedTotal}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = timerSnap.formattedRemaining,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (timerSnap.phase == "paused") CairnStatusWarn else MaterialTheme.colorScheme.primary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (timerSnap.phase) {
                        "paused" -> Button(
                            onClick = onResumeTimer,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Resume") }
                        "short_rest", "long_rest", "custom_rest" -> Button(
                            onClick = onResumeWorkFromRest,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Back to Work") }
                        else -> Button(
                            onClick = onPauseTimer,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Pause") }
                    }
                    OutlinedButton(
                        onClick = { onExtendTimer(5) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+5m", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { onStartRestTimer("short_rest", appState.timeBlockingSettings?.shortRestMinutes ?: 5) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Rest", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = onFinishTimer,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Finish", fontSize = 11.sp) }
                }
            }
        }

        // 0. Calm Low-Energy Mode Banner (when active)
        if (timeline.lowEnergyMode) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, CairnStatusPass)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.BatterySaver, contentDescription = null, tint = CairnStatusPass, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "Low-Energy Mode · ${timeline.counts.totalActionable} remaining",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Calm essentials prioritized without pressure.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onToggleLowEnergy,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text("Standard", fontSize = 11.sp) }
                }
            }
        }

        // 1. Focal "NOW" Card — Hybrid Direction: Active Session Focus when running, Now-first Practice Rail otherwise
        val isFocalActive = focal?.derived?.canonicalState == CanonicalBlockState.ACTIVE && !focal.derived.isPaused
        val isFocalPaused = focal?.derived?.isPaused == true
        val hasResolvedBlocks = timeline.counts.completed + timeline.counts.skipped > 0
        val focalHeader = when {
            isFocalActive -> "ACTIVE SESSION FOCUS"
            isFocalPaused -> "NOW-FIRST PRACTICE RAIL · PAUSED"
            focal != null -> "NOW-FIRST PRACTICE RAIL · UP NEXT"
            hasResolvedBlocks && timeline.recoveryBlocks.isEmpty() -> "NOW-FIRST PRACTICE RAIL · DAY COMPLETE"
            hasResolvedBlocks -> "NOW-FIRST PRACTICE RAIL · RECOVERY"
            else -> "NOW-FIRST PRACTICE RAIL · OPEN DAY"
        }
        SanctuarySectionCard(title = focalHeader) {
            if (focal == null) {
                if (categoryFilter != "all") {
                    Text(
                        text = "No active or scheduled blocks match the selected category on ${DateTimeUtils.getDayLabel(timeline.selectedDate)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onClearCategoryFilter,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(primaryAction.label) }
                } else if (hasResolvedBlocks) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, CairnStatusPass.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "Day completed",
                                tint = CairnStatusPass,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Planned blocks resolved for ${DateTimeUtils.getDayLabel(timeline.selectedDate)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Finished ${timeline.counts.completed} block(s)" +
                                        if (timeline.counts.skipped > 0) " · ${timeline.counts.skipped} let go" else "" +
                                        ". Review what worked or record any unscheduled time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Button(
                        onClick = onOpenReview,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Open Review Ledger", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onOpenUnplannedLog,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Log past time", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = onOpenCreateNew,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Add Block", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = onOpenPlan,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Open Plan", fontSize = 12.sp) }
                    }
                } else {
                    Text(
                        text = "Your ${DateTimeUtils.getDayLabel(timeline.selectedDate)} is open. Schedule your first block or log time you already spent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onOpenCreateNew,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(primaryAction.label)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onOpenUnplannedLog,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Log past time", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = onOpenPlan,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Open Plan", fontSize = 12.sp) }
                    }
                }
            } else {
                val block = focal.block
                val derived = focal.derived
                val cat = categoryMap[block.category]
                val energyBadge = TimeBlockingEngine.getEnergyBadge(block.tags.orEmpty(), block.category)
                val linkedSys = block.linkedSystemId?.let { systemMap[it] }
                val elapsedSummary = remember(block, nowMinutes, timeline.isToday) {
                    TimeBlockLifecycleEngine.computePlannedVsElapsed(
                        block = block,
                        nowMinutes = nowMinutes,
                        isToday = timeline.isToday
                    )
                }

                val focalSurfaceColor = if (isFocalActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                }
                val focalBorder = if (isFocalActive) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = focalSurfaceColor,
                    border = focalBorder
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Step A: Current State
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CanonicalStatePill(derived = derived)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = derived.timeRangeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (block.hardAlarmEnabled == true) {
                                    Icon(Icons.Default.Alarm, contentDescription = "Hard alarm enabled", tint = CairnTimeAlertRed, modifier = Modifier.size(16.dp))
                                } else if (block.reminderEnabled == true) {
                                    Icon(Icons.Default.Notifications, contentDescription = "Reminder enabled", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        // Step B: Planned vs Elapsed Readout
                        Text(
                            text = elapsedSummary.displayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Step C: Activity Title
                        Text(
                            text = "${cat?.icon ?: "📌"} ${block.title}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )

                        Text(
                            text = "${energyBadge.icon} ${energyBadge.label} · ${cat?.name ?: block.category}" +
                                if (linkedSys != null) " · ${linkedSys.icon} ${linkedSys.name}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Step D: ONE Primary Action (Start / Resume / Finish)
                        Button(
                            onClick = {
                                when (primaryAction.kind) {
                                    NowPrimaryActionKind.START -> onStartBlock(block.id)
                                    NowPrimaryActionKind.RESUME -> onResumeBlock(block.id)
                                    NowPrimaryActionKind.COMPLETE -> onToggleComplete(block.id)
                                    NowPrimaryActionKind.PAUSE -> onPauseBlock(block.id)
                                    NowPrimaryActionKind.SCHEDULE_FIRST -> onOpenCreateNew()
                                    NowPrimaryActionKind.CLEAR_FILTER -> onClearCategoryFilter()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            val primaryIcon = when (primaryAction.kind) {
                                NowPrimaryActionKind.COMPLETE -> Icons.Default.Check
                                NowPrimaryActionKind.PAUSE -> Icons.Default.Pause
                                NowPrimaryActionKind.SCHEDULE_FIRST -> Icons.Default.Add
                                else -> Icons.Default.PlayArrow
                            }
                            Icon(primaryIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(primaryAction.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }

                        // Step E: Quiet Secondary Actions + "Details & options" Progressive Disclosure
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isFocalActive) {
                                OutlinedButton(
                                    onClick = { onPauseBlock(block.id) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pause", fontSize = 12.sp)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onStartFocus(block) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Focus", fontSize = 12.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenUnplannedLog,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text("Log past time", fontSize = 12.sp) }
                        }

                        OutlinedButton(
                            onClick = { showFocalDetails = !showFocalDetails },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                if (showFocalDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (showFocalDetails) "Hide details & options" else "Details & options", fontSize = 12.sp)
                        }

                        if (showFocalDetails) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!block.notes.isNullOrBlank()) {
                                    Text(
                                        text = block.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isFocalActive) {
                                        OutlinedButton(
                                            onClick = { onStartFocus(block) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) { Text("Focus view", fontSize = 11.sp) }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onToggleComplete(block.id) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) { Text("Finish", fontSize = 11.sp) }
                                    }
                                    OutlinedButton(
                                        onClick = { onRescheduleBlock(block.id, RescheduleTarget.OffsetMinutes(30, DateTimeUtils.todayStr())) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Move +30m", fontSize = 11.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            onRescheduleBlock(
                                                block.id,
                                                RescheduleTarget.NextFree(dateStr = timeline.selectedDate, todayStr = DateTimeUtils.todayStr())
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Move slot", fontSize = 11.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            onRescheduleBlock(
                                                block.id,
                                                RescheduleTarget.Recover15m(todayStr = DateTimeUtils.todayStr())
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Recover 15m", fontSize = 11.sp) }
                                    OutlinedButton(
                                        onClick = { onSkipBlock(block.id) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Let go", fontSize = 11.sp) }
                                    OutlinedButton(
                                        onClick = { onEditBlock(block) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Edit block", fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }

                timeline.upNextAfterFocal?.let { afterNext ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onEditBlock(afterNext.block) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "After this: ${afterNext.derived.timeRangeLabel} · ${afterNext.block.title}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text("${afterNext.derived.durationMinutes}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // 2. Calm 3-Choice Recovery Shelf (strictly non-cascading, warm amber tone)
        if (timeline.recoveryBlocks.isNotEmpty()) {
            val recoveryLimit = if (showAllRecovery) timeline.recoveryBlocks.size else if (timeline.lowEnergyMode) 2 else 3
            val shownRecovery = timeline.recoveryBlocks.take(recoveryLimit)
            SanctuarySectionCard(title = "CALM RECOVERY (${timeline.recoveryBlocks.size}) · NON-CASCADING") {
                Text(
                    text = "Plans shifted. Pick a calm 15m recovery step, move to an open window, or let it go without pushing later blocks.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                shownRecovery.forEach { entry ->
                    val block = entry.block
                    val derived = entry.derived
                    val choices = TimeBlockLifecycleEngine.calmRecoveryChoices(derived.isPaused)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, CairnStatusWarn.copy(alpha = 0.65f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CanonicalStatePill(derived = derived)
                                Text(
                                    text = "${derived.timeRangeLabel} · ${derived.durationMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = block.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                choices.forEach { choice ->
                                    val onChoiceClick: () -> Unit = {
                                        when (choice.id) {
                                            CalmRecoveryChoiceId.RECOVER_15M -> {
                                                if (derived.isPaused) {
                                                    onResumeBlock(block.id)
                                                } else {
                                                    onRescheduleBlock(
                                                        block.id,
                                                        RescheduleTarget.Recover15m(todayStr = DateTimeUtils.todayStr())
                                                    )
                                                }
                                            }
                                            CalmRecoveryChoiceId.NEXT_FREE -> {
                                                onRescheduleBlock(
                                                    block.id,
                                                    RescheduleTarget.NextFree(dateStr = timeline.selectedDate, todayStr = DateTimeUtils.todayStr())
                                                )
                                            }
                                            CalmRecoveryChoiceId.SKIP -> onSkipBlock(block.id)
                                        }
                                    }
                                    if (choice.id == CalmRecoveryChoiceId.RECOVER_15M) {
                                        Button(
                                            onClick = onChoiceClick,
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                                        ) { Text(choice.label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    } else {
                                        OutlinedButton(
                                            onClick = onChoiceClick,
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                                        ) { Text(choice.label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { onCreateRecoveryAdaptation(block.id, true) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) { Text("Adapt min step", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                OutlinedButton(
                                    onClick = { onPauseOrRetirePlan(block.id, "pause") },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) { Text("Pause plan", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                OutlinedButton(
                                    onClick = { onPauseOrRetirePlan(block.id, "retire") },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) { Text("Retire", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                            OutlinedButton(
                                onClick = { onOpenPastLogForBlock(block) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Log what actually happened", fontSize = 11.sp)
                            }
                        }
                    }
                }
                if (timeline.recoveryBlocks.size > recoveryLimit || (showAllRecovery && timeline.recoveryBlocks.size > 3)) {
                    OutlinedButton(
                        onClick = { showAllRecovery = !showAllRecovery },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (showAllRecovery) "Show fewer"
                            else "Show all ${timeline.recoveryBlocks.size} items"
                        )
                    }
                }
            }
        }

        // 3. Compact Upcoming Schedule Preview (keeps Now quiet; links cleanly to Plan)
        val remainingEntries = timeline.timelineEntries.filter { entry ->
            entry.block.id != focal?.block?.id &&
                entry.derived.canonicalState != CanonicalBlockState.MISSED &&
                !entry.derived.isPaused
        }
        val visibleUpcoming = if (timeline.lowEnergyMode) {
            remainingEntries.filter { TimeBlockLifecycleEngine.isLowEnergyPriorityBlock(it.block, essentialIds) }.take(3)
        } else {
            remainingEntries.take(4)
        }
        SanctuarySectionCard(
            title = "NEXT IN YOUR DAY (${remainingEntries.size})",
            actionLabel = "Full Plan",
            onAction = onOpenPlan
        ) {
            if (visibleUpcoming.isEmpty()) {
                Text(
                    text = if (remainingEntries.isEmpty()) {
                        "No other scheduled blocks waiting today. Use Plan to map upcoming blocks or flexible ideas."
                    } else {
                        "Essentials complete — switch to Full Plan to view optional blocks."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                visibleUpcoming.forEach { entry ->
                    CompactNowAgendaRow(
                        entry = entry,
                        category = categoryMap[entry.block.category],
                        onStartBlock = { onStartBlock(entry.block.id) },
                        onEditBlock = { onEditBlock(entry.block) }
                    )
                }
                if (remainingEntries.size > visibleUpcoming.size) {
                    OutlinedButton(
                        onClick = onOpenPlan,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("View all ${remainingEntries.size} remaining in Plan") }
                }
            }
        }

        // 4. Low-Friction Quick Add Bar (Progressive Options Disclosure)
        SanctuarySectionCard(
            title = "QUICK ADD TO TODAY",
            actionLabel = if (showQuickOptions) "Simple" else "Options",
            onAction = { showQuickOptions = !showQuickOptions }
        ) {
            OutlinedTextField(
                value = quickTitle,
                onValueChange = {
                    quickTitle = it
                    if (quickError != null) quickError = null
                },
                placeholder = { Text("What are you blocking time for?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (quickError != null) {
                Text(
                    text = quickError!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (showQuickOptions) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15, 25, 45, 60).forEach { mins ->
                        FilterChip(
                            selected = quickDuration == mins,
                            onClick = { quickDuration = mins },
                            label = { Text("${mins}m", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    listOf(
                        "next_free" to "Next slot",
                        "now" to "Start now",
                        "unscheduled" to "Flexible"
                    ).forEach { (key, lbl) ->
                        FilterChip(
                            selected = quickPlacement == key,
                            onClick = { quickPlacement = key },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (quickTitle.trim().isEmpty()) {
                            quickError = "Enter a block title to add."
                            return@Button
                        }
                        val placementEnum = when (quickPlacement) {
                            "now" -> QuickPlacement.NOW
                            "unscheduled" -> QuickPlacement.UNSCHEDULED
                            else -> QuickPlacement.NEXT_FREE
                        }
                        onQuickCreate(
                            QuickCreateBlockInput(
                                title = quickTitle.trim(),
                                date = timeline.selectedDate,
                                durationMinutes = quickDuration,
                                placement = placementEnum,
                                category = if (categoryFilter != "all") categoryFilter else "deep-work",
                                energy = if (timeline.lowEnergyMode) "low" else "medium"
                            )
                        )
                        quickTitle = ""
                        quickError = null
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add (${quickDuration}m)")
                }
                OutlinedButton(
                    onClick = onOpenCreateNew,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Full Options") }
            }
        }
    }
}

@Composable
private fun CompactNowAgendaRow(
    entry: TimelineAgendaEntry,
    category: CategoryTag?,
    onStartBlock: () -> Unit,
    onEditBlock: () -> Unit
) {
    val block = entry.block
    val derived = entry.derived
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onEditBlock)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${derived.timeRangeLabel} · ${derived.durationMinutes}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${category?.icon ?: "📌"} ${block.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onStartBlock,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) { Text("Start", fontSize = 11.sp) }
        }
    }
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
    visualViewsContent: @Composable () -> Unit,
    selectedCanvas: String = "wave",
    onSelectCanvas: (String) -> Unit = {},
    waveDialProjection: TimeBlockLifecycleEngine.WaveDialDayProjection? = null,
    ambientGradientEnabled: Boolean = true,
    onJumpToDate: (String) -> Unit = {},
    onCopyDayPlan: (sourceDate: String, targetDate: String) -> Unit = { _, _ -> },
    onResizeBlock: (String, Int) -> Unit = { _, _ -> },
    onDuplicateBlock: (String) -> Unit = {},
    onCombineAdjacent: (String, String) -> Unit = { _, _ -> },
    onSwitchVariant: (String, String) -> Unit = { _, _ -> },
    onPauseOrRetirePlan: (String, String) -> Unit = { _, _ -> }
) {
    val systemMap = remember(appState.systems) { appState.systems.orEmpty().associateBy { it.id } }
    var showArchiveSection by rememberSaveable { mutableStateOf(false) }
    val today = remember { DateTimeUtils.todayStr() }
    val tomorrow = remember(today) { DateTimeUtils.addDays(today, 1) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Future-day quick navigation + Copy Day planning toolbar
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        today to "Today",
                        tomorrow to "Tomorrow",
                        DateTimeUtils.addDays(today, 2) to "+2d",
                        DateTimeUtils.addDays(today, 3) to "+3d"
                    ).forEach { (dateIso, lbl) ->
                        FilterChip(
                            selected = timeline.selectedDate == dateIso,
                            onClick = { onJumpToDate(dateIso) },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val target = if (timeline.selectedDate == today) tomorrow else DateTimeUtils.addDays(timeline.selectedDate, 1)
                            onCopyDayPlan(timeline.selectedDate, target)
                            onJumpToDate(target)
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text("Copy Day -> Next", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = onOpenSplitRange,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text("Split Range", fontSize = 11.sp) }
                    if (categoryFilter != "all") {
                        OutlinedButton(
                            onClick = onClearCategoryFilter,
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("All Categories", fontSize = 11.sp) }
                    }
                }
            }
        }

        // Primary Plan Canvas Switcher: Wave Horizon (default) | Radial Dial | Grid (Secondary)
        WaveDialCanvasSwitcher(
            selectedCanvas = selectedCanvas,
            onSelectCanvas = onSelectCanvas
        )

        if (selectedCanvas == "grid") {
            visualViewsContent()
        } else if (selectedCanvas == "dial" && waveDialProjection != null) {
            RadialDialFocusArcSection(
                projection = waveDialProjection,
                activeTimer = appState.activeTimeBlockTimer,
                categoryMap = categoryMap,
                onStartFocusForFocal = {
                    val focalBlock = waveDialProjection.timeline.focalBlock?.block
                    if (focalBlock != null) {
                        onStartFocus(focalBlock)
                    } else {
                        onOpenCreateNew()
                    }
                },
                onOpenCreateNew = onOpenCreateNew,
                onEditBlockById = { id ->
                    timeline.timelineEntries.firstOrNull { it.block.id == id }?.let { onEditBlock(it.block) }
                },
                onResizeBlockById = { id, newDur -> onResizeBlock(id, newDur) },
                onStartBlockById = { id -> onStartBlock(id) }
            )
        } else if (waveDialProjection != null) {
            EnergyWaveHorizonTimeline(
                projection = waveDialProjection,
                categoryMap = categoryMap,
                ambientGradientEnabled = ambientGradientEnabled,
                onStartBlock = onStartBlock,
                onPauseBlock = onPauseBlock,
                onResumeBlock = onResumeBlock,
                onStartFocus = onStartFocus,
                onEditBlock = onEditBlock,
                onCreateAtSlot = onCreateAtSlot,
                onOpenCreateNew = onOpenCreateNew,
                onResizeBlock = onResizeBlock,
                onDuplicateBlock = onDuplicateBlock,
                onCombineAdjacent = onCombineAdjacent,
                onSwitchVariant = onSwitchVariant
            )
        } else {
            val remainingHours = formatMinsShort(timeline.counts.remainingPlannedMinutes)
            SanctuarySectionCard(
                title = "FLEXIBLE DAY RAIL · DAY PLAN (${timeline.timelineEntries.size} · $remainingHours remaining)",
                actionLabel = "+ Add Block",
                onAction = onOpenCreateNew
            ) {
                if (timeline.timelineEntries.isEmpty()) {
                    Text(
                        text = if (categoryFilter != "all") {
                            "No planned blocks match this category filter."
                        } else {
                            "No blocks scheduled for ${DateTimeUtils.getDayLabel(timeline.selectedDate)} yet. Add one or auto-fit from Flexible blocks below."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onOpenCreateNew,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Schedule First Block")
                    }
                } else {
                    timeline.timelinePeriods.forEach { periodGroup ->
                        val periodMins = periodGroup.entries.sumOf { it.derived.durationMinutes }
                        Text(
                            text = "${periodGroup.label.uppercase()} · ${periodGroup.entries.size} (${formatMinsShort(periodMins)})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp).semantics { heading() }
                        )
                        periodGroup.entries.forEach { entry ->
                            if (entry.gapBeforeMinutes >= 15 && entry.gapStartTime != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { onCreateAtSlot(entry.gapStartTime) }
                                        .semantics {
                                            contentDescription = "Open ${entry.gapBeforeMinutes} minute window at ${entry.gapStartTime}. Tap to add block."
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${entry.gapStartTime} · ${entry.gapBeforeMinutes}m open window",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "+ Fill window",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            HierarchicalTimelineBlockCard(
                                entry = entry,
                                category = categoryMap[entry.block.category],
                                linkedSystemName = entry.block.linkedSystemId?.let { systemMap[it]?.let { s -> "${s.icon} ${s.name}" } },
                                onStartBlock = onStartBlock,
                                onPauseBlock = onPauseBlock,
                                onResumeBlock = onResumeBlock,
                                onToggleComplete = onToggleComplete,
                                onSkipBlock = onSkipBlock,
                                onRescheduleOffset30 = {
                                    onRescheduleBlock(entry.block.id, RescheduleTarget.OffsetMinutes(30, DateTimeUtils.todayStr()))
                                },
                                onStartFocus = { onStartFocus(entry.block) },
                                onEditBlock = { onEditBlock(entry.block) }
                            )
                        }
                    }
                }
            }
        }

        // Flexible & Unscheduled Pool
        SanctuarySectionCard(title = "FLEXIBLE & UNSCHEDULED (${timeline.unscheduledBlocks.size})") {
            OutlinedTextField(
                value = backlogQuery,
                onValueChange = onBacklogQueryChange,
                placeholder = { Text("Search flexible blocks...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val shown = timeline.unscheduledBlocks.filter {
                backlogQuery.isBlank() || it.block.title.contains(backlogQuery, ignoreCase = true)
            }
            if (shown.isEmpty()) {
                Text(
                    text = if (backlogQuery.isNotBlank()) "No flexible blocks match '$backlogQuery'." else "No flexible blocks waiting — everything is placed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val displayLimit = if (timeline.lowEnergyMode) 3 else 6
                shown.take(displayLimit).forEach { item ->
                    val block = item.block
                    val derived = item.derived
                    val cat = categoryMap[block.category]
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CanonicalStatePill(derived = derived)
                                Text(
                                    text = "${derived.durationMinutes}m · ${cat?.name ?: block.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${cat?.icon ?: "📌"} ${block.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onRescheduleBlock(
                                            block.id,
                                            RescheduleTarget.NextFree(dateStr = timeline.selectedDate, todayStr = DateTimeUtils.todayStr())
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Place in Day", fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = { onStartBlock(block.id) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Start Now", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = { onEditBlock(block) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Edit", fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Completed & Skipped Archive
        if (timeline.archiveBlocks.isNotEmpty()) {
            SanctuarySectionCard(
                title = "RESOLVED TODAY (${timeline.archiveBlocks.size})",
                actionLabel = if (showArchiveSection) "Hide" else "Show",
                onAction = { showArchiveSection = !showArchiveSection }
            ) {
                Text(
                    text = "Completed: ${timeline.counts.completed} · Let go / Skipped: ${timeline.counts.skipped}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (showArchiveSection) {
                    timeline.archiveBlocks.forEach { item ->
                        val block = item.block
                        val derived = item.derived
                        val isDone = derived.canonicalState == CanonicalBlockState.COMPLETED
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CanonicalStatePill(derived = derived)
                                    Text(
                                        text = derived.timeRangeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isDone) {
                                                onToggleComplete(block.id)
                                            } else {
                                                onRescheduleBlock(
                                                    block.id,
                                                    RescheduleTarget.NextFree(dateStr = timeline.selectedDate, todayStr = DateTimeUtils.todayStr())
                                                )
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isDone) "Reopen" else "Restore to Slot", fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onEditBlock(block) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Edit", fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CanonicalStatePill(derived: DerivedBlockStateInfo) {
    val (bg, fg, icon) = when {
        derived.canonicalState == CanonicalBlockState.ACTIVE ->
            Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, Icons.Default.PlayArrow)
        derived.canonicalState == CanonicalBlockState.COMPLETED ->
            Triple(CairnStatusPass.copy(alpha = 0.16f), CairnStatusPass, Icons.Default.Check)
        derived.canonicalState == CanonicalBlockState.MISSED ->
            Triple(CairnStatusWarn.copy(alpha = 0.16f), CairnStatusWarn, Icons.Default.WarningAmber)
        derived.isPaused ->
            Triple(CairnStatusWarn.copy(alpha = 0.18f), CairnStatusWarn, Icons.Default.Pause)
        derived.canonicalState == CanonicalBlockState.SKIPPED ->
            Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Default.SkipNext)
        derived.canonicalState == CanonicalBlockState.UNSCHEDULED ->
            Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Default.Schedule)
        else ->
            Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary, Icons.Default.Schedule)
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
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
                fontWeight = FontWeight.Bold,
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
    val block = entry.block
    val derived = entry.derived
    val energyBadge = TimeBlockingEngine.getEnergyBadge(block.tags.orEmpty(), block.category)
    val borderColor = when {
        derived.canonicalState == CanonicalBlockState.ACTIVE -> MaterialTheme.colorScheme.primary
        derived.canonicalState == CanonicalBlockState.MISSED -> CairnStatusWarn
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) {
                contentDescription = "${block.title}, ${derived.stateLabel}, ${derived.timeRangeLabel}, ${derived.durationMinutes} minutes"
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CanonicalStatePill(derived = derived)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${derived.timeRangeLabel} · ${derived.durationMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (block.hardAlarmEnabled == true) {
                        Icon(Icons.Default.Alarm, contentDescription = "Hard alarm enabled", tint = CairnTimeAlertRed, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Text(
                text = "${category?.icon ?: "📌"} ${block.title}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "${energyBadge.icon} ${energyBadge.label} · ${category?.name ?: block.category}" +
                    if (linkedSystemName != null) " · $linkedSystemName" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when {
                    derived.isPaused -> {
                        Button(
                            onClick = { onResumeBlock(block.id) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Resume", fontSize = 11.sp) }
                    }
                    derived.canonicalState == CanonicalBlockState.ACTIVE -> {
                        Button(
                            onClick = { onToggleComplete(block.id) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Finish", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = { onPauseBlock(block.id) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Pause", fontSize = 11.sp) }
                    }
                    else -> {
                        OutlinedButton(
                            onClick = { onStartBlock(block.id) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Start", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = { onToggleComplete(block.id) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Finish", fontSize = 11.sp) }
                    }
                }
                OutlinedButton(
                    onClick = onStartFocus,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Focus", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = onRescheduleOffset30,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Move +30m", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = { onSkipBlock(block.id) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Let go", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = onEditBlock,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Edit", fontSize = 11.sp) }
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Day Summary vs Week & 28-Day Patterns Toggle (consolidated under Review)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("day" to "Day Summary", "week" to "Week & 28-Day Patterns").forEach { (id, label) ->
                    val selectedTab = reviewScope == id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedTab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { reviewScope = id }
                            .semantics {
                                role = Role.Tab
                                selected = selectedTab
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedTab) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (reviewScope == "week") {
            TimeBlockingWeekTabSection(
                selectedDate = selectedDate,
                weeklyOverview = weeklyOverview,
                onJumpToTodayDate = onJumpToNowDate
            )
        } else {
        // 0. Honest Review Ledger: What Actually Happened Today
        SanctuarySectionCard(
            title = "HONEST REVIEW LEDGER · WHAT HAPPENED",
            actionLabel = "Plan Tomorrow",
            onAction = { onJumpToPlanDate(DateTimeUtils.addDays(selectedDate, 1)) }
        ) {
            Text(
                text = "Planned ${formatMinsShort(dayOverview.plannedMinutes)} · Logged ${formatMinsShort(dayOverview.totalMinutesSpent)} total (${formatMinsShort(dayOverview.unplannedMinutesDeduplicated)} unplanned net).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "$lbl: $count",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = "Past log precision: ${reviewInsights.exactLogsCount} exact · ${reviewInsights.approximateLogsCount} approximate",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onOpenUnplannedLog,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Log past time")
            }

            if (reviewInsights.frictionPatterns.isNotEmpty() ||
                reviewInsights.recoveryDecisions.isNotEmpty() ||
                reviewInsights.nextAdjustments.isNotEmpty() ||
                reviewInsights.energyPairs.isNotEmpty()
            ) {
                HorizontalDivider()
                Text("PATTERNS, RECOVERY & ENERGY CHECK-INS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                if (reviewInsights.frictionPatterns.isNotEmpty()) {
                    val topFric = reviewInsights.frictionPatterns.take(4).joinToString(" · ") { "${it.tag} (${it.count}×)" }
                    Text("Top friction: $topFric", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (reviewInsights.recoveryDecisions.isNotEmpty()) {
                    reviewInsights.recoveryDecisions.take(3).forEach { dec ->
                        Text("Recovery: $dec", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (reviewInsights.nextAdjustments.isNotEmpty()) {
                    reviewInsights.nextAdjustments.take(3).forEach { adj ->
                        Text("Next adjustment: $adj", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                if (reviewInsights.energyPairs.isNotEmpty()) {
                    reviewInsights.energyPairs.take(3).forEach { pair ->
                        Text(
                            text = "Energy (${pair.title}): ${pair.before} -> ${pair.after}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (dayPastLogs.isEmpty()) {
                Text(
                    text = "No past-time or unscheduled logs recorded for ${DateTimeUtils.getDayLabel(selectedDate)} yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                HorizontalDivider()
                Text(
                    text = "PAST & UNSCHEDULED LOGS (${dayPastLogs.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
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
                        CairnStatusWarn
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, cardBorderColor)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$windowLabel · ${cat?.icon ?: "📌"} ${cat?.name ?: log.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${log.durationMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = log.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )

                            val metaParts = buildList {
                                add(linkInfo.displayLabel)
                                if (outcomeText != null) add("$outcomeText$partialSuffix")
                                if (log.interrupted == true) add("Interrupted")
                            }
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (linkInfo.isOrphaned) CairnStatusWarn else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!log.whatWasDone.isNullOrBlank()) {
                                Text(
                                    text = "Did: ${log.whatWasDone}",
                                    style = MaterialTheme.typography.bodySmall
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!log.nextAdjustment.isNullOrBlank()) {
                                Text(
                                    text = "Next adjustment: ${log.nextAdjustment}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (!log.notes.isNullOrBlank()) {
                                Text(
                                    text = log.notes,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (log.hasConflictWithPlanned == true) {
                                Text(
                                    text = log.conflictDetails?.takeIf { it.isNotBlank() } ?: "Overlaps a planned block window.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CairnStatusWarn
                                )
                            }

                            val edits = log.editHistory.orEmpty()
                            if (edits.isNotEmpty()) {
                                Text(
                                    text = "Edited ${edits.size}× · Latest: ${edits.last().summary}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (confirmDeleteLogId == log.id) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { confirmDeleteLogId = null },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Keep", fontSize = 12.sp) }
                                    Button(
                                        onClick = {
                                            confirmDeleteLogId = null
                                            onDeletePastLog(log.id)
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Confirm Delete", fontSize = 12.sp) }
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onEditPastLog(log) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit log", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { confirmDeleteLogId = log.id },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (pendingCheckIns.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "${pendingCheckIns.size} finished block(s) awaiting check-in:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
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
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedButton(
                            onClick = { onOpenCheckIn(pending) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Check In", fontSize = 11.sp) }
                    }
                }
            }
        }

        // 1. Where Your Day Went (24h Allocation Strip)
        val approxLogs = dayPastLogs.filter {
            it.timePrecision == "approximate" || !TimeBlockLifecycleEngine.isValidHHMM(it.startTime)
        }
        SanctuarySectionCard(title = "WHERE YOUR DAY WENT (24H ALLOCATION)") {
            Text(
                "Tap any band to inspect how sleep, scheduled blocks, unplanned logs, and open windows divide the 24h day.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                allocationSegments.forEach { seg ->
                    val segColor = when (seg.kind) {
                        "sleep" -> MaterialTheme.colorScheme.outlineVariant
                        "free" -> MaterialTheme.colorScheme.surfaceVariant
                        else -> parseHexColorOrNull(seg.color) ?: MaterialTheme.colorScheme.primary
                    }
                    Box(
                        modifier = Modifier
                            .weight(max(1, seg.minutes).toFloat())
                            .height(28.dp)
                            .background(segColor)
                            .clickable { selectedSegment = seg }
                    )
                }
            }
            if (approxLogs.isNotEmpty()) {
                val approxTotalMins = approxLogs.sumOf { it.durationMinutes }
                Text(
                    text = "${approxLogs.size} approximate past log(s) (${formatMinsShort(approxTotalMins)}) count toward daily totals without pinning fake times to the 24h clock bar.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selectedSegment != null) {
                val seg = selectedSegment!!
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(seg.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text("${seg.startTime}–${seg.endTime} (${seg.kind})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${seg.minutes}m (${"%.1f".format(seg.percentOfDay)}%)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // 2. Planned vs Actual Time + Overlap-safe Notice
        SanctuarySectionCard(title = "PLANNED VS ACTUAL TIME") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniPill("Planned", formatMinsShort(dayOverview.plannedMinutes), Modifier.weight(1f))
                MetricMiniPill("Actual Planned", formatMinsShort(dayOverview.actualPlannedMinutes), Modifier.weight(1f))
                MetricMiniPill("Unplanned (Net)", formatMinsShort(dayOverview.unplannedMinutesDeduplicated), Modifier.weight(1f))
                MetricMiniPill("Total Spent", formatMinsShort(dayOverview.totalMinutesSpent), Modifier.weight(1f))
            }

            val maxScale = max(60, max(dayOverview.plannedMinutes, dayOverview.totalMinutesSpent)).toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ComparisonBarRow("Planned", dayOverview.plannedMinutes, maxScale, MaterialTheme.colorScheme.outlineStrongOrPrimary())
                ComparisonBarRow("Actual Blocks", dayOverview.actualPlannedMinutes, maxScale, MaterialTheme.colorScheme.primary)
                if (dayOverview.unplannedMinutesDeduplicated > 0) {
                    ComparisonBarRow("Unplanned Net", dayOverview.unplannedMinutesDeduplicated, maxScale, CairnEmberLight)
                }
            }

            if (dayOverview.unplannedMinutesRaw > dayOverview.unplannedMinutesDeduplicated) {
                val deducted = dayOverview.unplannedMinutesRaw - dayOverview.unplannedMinutesDeduplicated
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp), tint = CairnStatusWarn)
                        Text(
                            "Overlap-safe deduplication removed ${deducted}m of unplanned time that overlapped completed blocks.",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // 3. Category Breakdown Donut + Top Categories + Block Variance Log
        SanctuarySectionCard(title = "CATEGORY BREAKDOWN & BLOCK LOG") {
            if (dayOverview.categoryBreakdown.isEmpty()) {
                Text("No scheduled or logged blocks on this day yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val slices = dayOverview.categoryBreakdown.filter { it.totalSpentMinutes > 0 || it.plannedMinutes > 0 }.take(6)
                val totalForDonut = max(1, slices.sumOf { if (it.totalSpentMinutes > 0) it.totalSpentMinutes else it.plannedMinutes })
                val fallbackPrimary = MaterialTheme.colorScheme.primary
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
                                style = Stroke(width = 20f, cap = StrokeCap.Butt)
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
                                            .background(parseHexColorOrNull(cat.color) ?: MaterialTheme.colorScheme.primary)
                                    )
                                    Text("${cat.icon} ${cat.name}", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${formatMinsShort(mins)} (${cat.sharePercent}%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (dayOverview.blockVariances.isNotEmpty()) {
                HorizontalDivider()
                Text("BLOCK-BY-BLOCK VARIANCE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                dayOverview.blockVariances.take(10).forEach { row ->
                    val varLabel = when {
                        !row.isCompleted -> row.outcome
                        row.varianceMinutes > 0 -> "+${row.varianceMinutes}m over"
                        row.varianceMinutes < 0 -> "${row.varianceMinutes}m under"
                        else -> "exact"
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${row.scheduledTime} ${row.title}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(
                            "${row.actualMinutes}/${row.plannedMinutes}m ($varLabel)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (row.isCompleted) CairnStatusPass else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. How Completion Tracks Time + Inline Category Manager
        SanctuarySectionCard(
            title = "TRACKING & CATEGORIES",
            actionLabel = if (showCategoryManager) "Hide Categories" else "Manage Categories",
            onAction = { showCategoryManager = !showCategoryManager }
        ) {
            Text("How block completion captures time:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "ask_minutes" to "Ask actual minutes",
                    "auto_planned" to "Use planned time",
                    "timer" to "Focus timer tracks"
                ).forEach { (prefId, label) ->
                    FilterChip(
                        selected = tbState.settings.trackingPreference == prefId,
                        onClick = { onUpdateSettings(tbState.settings.copy(trackingPreference = prefId)) },
                        label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            if (showCategoryManager) {
                HorizontalDivider()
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
                Button(
                    onClick = {
                        if (newCatName.isNotBlank()) {
                            onAddCategory(newCatName.trim(), newCatIcon.ifBlank { "✨" }, "#E4572E")
                            newCatName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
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
                            Button(onClick = {
                                if (renameDraft.isNotBlank()) {
                                    onRenameCategory(cat.id, renameDraft.trim())
                                }
                                renamingCatId = null
                            }) { Text("Save", fontSize = 11.sp) }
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
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (cat.isCustom == true) {
                                    IconButton(onClick = {
                                        renamingCatId = cat.id
                                        renameDraft = cat.name
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Rename Category", modifier = Modifier.size(16.dp))
                                    }
                                    OutlinedButton(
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
            title = "DAY REFLECTION & EVENING SHUTDOWN",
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
            OutlinedButton(
                onClick = onOpenShutdown,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp))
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
    var inspectedCellDate by remember { mutableStateOf(selectedDate) }
    val inspectedCell = weeklyOverview.heatmapDays.firstOrNull { it.date == inspectedCellDate }
    val maxDayTotal = max(60, weeklyOverview.weekDays.maxOfOrNull { max(it.plannedMinutes, it.totalMinutesSpent) } ?: 60)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SanctuarySectionCard(title = "WEEKLY OVERVIEW (${weeklyOverview.startDate} – ${weeklyOverview.endDate})") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniPill("Week Total", formatMinsShort(weeklyOverview.totalMinutesSpent), Modifier.weight(1f))
                MetricMiniPill("Daily Avg", formatMinsShort(weeklyOverview.avgMinutesPerDay), Modifier.weight(1f))
                MetricMiniPill("Peak Day", weeklyOverview.mostFocusedDay?.takeLast(5) ?: "—", Modifier.weight(1f))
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
                            .clickable { onJumpToTodayDate(day.date) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(formatMinsShort(day.totalMinutesSpent), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(86.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (unplannedH > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((86f * unplannedH).dp)
                                            .background(CairnEmberLight)
                                    )
                                }
                                if (actualH > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((86f * actualH).dp)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(day.dayShort, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (weeklyOverview.categoryBreakdown.isNotEmpty()) {
                HorizontalDivider()
                Text("WEEKLY TIME BY CATEGORY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                weeklyOverview.categoryBreakdown.take(6).forEach { cat ->
                    val valMins = if (cat.totalSpentMinutes > 0) cat.totalSpentMinutes else cat.plannedMinutes
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${cat.icon} ${cat.name}", style = MaterialTheme.typography.bodySmall)
                        Text("${formatMinsShort(valMins)} (${cat.sharePercent}%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Interactive 28-Day Heatmap
        SanctuarySectionCard(title = "28-DAY CONSISTENCY HEATMAP") {
            Text(
                "Tap any day to inspect hours and jump straight into that day's agenda.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                weeklyOverview.heatmapDays.chunked(7).forEach { rowDays ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowDays.forEach { cell ->
                            val bg = when (cell.level) {
                                4 -> MaterialTheme.colorScheme.primary
                                3 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clickable { inspectedCellDate = cell.date },
                                shape = RoundedCornerShape(8.dp),
                                color = bg,
                                border = if (cell.date == inspectedCellDate) BorderStroke(1.5.dp, CairnEmberLight) else null
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        cell.date.takeLast(2),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (cell.level >= 3) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (inspectedCell != null) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(inspectedCell.date, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Spent ${formatMinsShort(inspectedCell.totalMinutesSpent)} • Planned ${formatMinsShort(inspectedCell.plannedMinutes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onJumpToTodayDate(inspectedCell.date) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Open Day in Now", fontSize = 11.sp) }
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
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Schedule Window, Chapters & Timer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                Text("Day Start Hour (${startHour}:00)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 6, 7, 8, 9).forEach { h ->
                        FilterChip(selected = startHour == h, onClick = { startHour = h }, label = { Text("${h}:00", fontSize = 11.sp) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }

                Text("Day End Hour (${endHour}:00)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(20, 21, 22, 23, 24).forEach { h ->
                        FilterChip(selected = endHour == h, onClick = { endHour = h }, label = { Text("${h}:00", fontSize = 11.sp) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }

                Text("Timeline Slot Interval", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30 to "30-min slots", 60 to "60-min slots").forEach { (mins, lbl) ->
                        FilterChip(selected = slotInterval == mins, onClick = { slotInterval = mins }, label = { Text(lbl, fontSize = 11.sp) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }

                Text("Completion Time Tracking", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ask_minutes" to "Ask minutes", "auto_planned" to "Use planned", "timer" to "Focus timer").forEach { (k, lbl) ->
                        FilterChip(selected = trackingPref == k, onClick = { trackingPref = k }, label = { Text(lbl, fontSize = 11.sp) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }

                Text("Default Plan Canvas", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("wave" to "Wave Horizon", "dial" to "Radial Dial").forEach { (id, lbl) ->
                        FilterChip(selected = preferredCanvas == id, onClick = { preferredCanvas = id }, label = { Text(lbl, fontSize = 11.sp) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ambient Day-Light Wash", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Visual only — non-diagnostic, stays legible if turned off.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = ambientGradientEnabled, onCheckedChange = { ambientGradientEnabled = it })
                }

                Text("Custom Day Chapter Labels", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = morningLabel, onValueChange = { morningLabel = it }, label = { Text("First Chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = afternoonLabel, onValueChange = { afternoonLabel = it }, label = { Text("Middle Chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = eveningLabel, onValueChange = { eveningLabel = it }, label = { Text("Late Chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Default Rest Intervals (Short / Long)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5 to 15, 10 to 20).forEach { (sr, lr) ->
                        FilterChip(
                            selected = shortRestMins == sr && longRestMins == lr,
                            onClick = { shortRestMins = sr; longRestMins = lr },
                            label = { Text("${sr}m / ${lr}m", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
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
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
    val ratio = (minutes.toFloat() / maxScale).coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(86.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(color)
            )
        }
        Text(formatMinsShort(minutes), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(46.dp))
    }
}

@Composable
private fun androidx.compose.material3.ColorScheme.outlineStrongOrPrimary(): Color = outlineVariant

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
