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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FocusSessionEngine
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.HabitAutomaticityAndCbtEngine
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimelineAgendaEntry
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.TodayScheduleStatus
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnMark
import com.selfcarehero.nativeapp.ui.theme.CairnFocusOrangeDeep
import com.selfcarehero.nativeapp.ui.theme.CairnShortcutAmber
import com.selfcarehero.nativeapp.ui.theme.CairnShortcutEmerald
import com.selfcarehero.nativeapp.ui.theme.CairnShortcutGold
import com.selfcarehero.nativeapp.ui.theme.CairnShortcutIris
import com.selfcarehero.nativeapp.ui.theme.CairnSuccessEmerald
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull
import com.selfcarehero.nativeapp.ui.theme.performIfEnabled
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit,
    modifier: Modifier = Modifier
) {
    val appState by viewModel.appState.collectAsState()
    val alarmHealth by viewModel.alarmHealth.collectAsState()
    val activeReminders by viewModel.activeReminders.collectAsState()
    val activeRoutine by viewModel.activeRoutine.collectAsState()
    val isStateLoading by viewModel.isStateLoading.collectAsState()
    val stateLoadError by viewModel.stateLoadError.collectAsState()
    val todayPluginSlotItems by viewModel.todayPluginSlotItems.collectAsState()

    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val today = remember { DateTimeUtils.todayStr() }
    val nowMinutes = remember(appState.timeBlocks, appState.connectedTimeBlocks) {
        DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
    }
    var recoveryEpoch by rememberSaveable { mutableIntStateOf(0) }

    // Loading state
    if (isStateLoading && stateLoadError == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                    Text(
                        text = "Loading your day...",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Restoring your local blocks, systems, and recall queue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    // Error state with Retry & Backup/Settings escape hatch
    if (stateLoadError != null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Could not load local workspace",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stateLoadError ?: "Please try loading again or inspect backups in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.retryLoadState() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                        OutlinedButton(
                            onClick = { onNavigate(SanctuaryRoute.SETTINGS) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Open Backups")
                        }
                    }
                }
            }
        }
        return
    }

    val commandResult = remember(appState, today, nowMinutes, activeReminders.size, recoveryEpoch) {
        runCatching {
            TodayNavigationEngine.buildTodayCommandCenterState(
                state = appState,
                todayStr = today,
                nowMinutes = nowMinutes,
                activeAlertsCount = activeReminders.size
            )
        }
    }

    // Recovery fallback state if state projection fails unexpectedly
    val cmd = commandResult.getOrNull()
    if (cmd == null) {
        val reason = commandResult.exceptionOrNull()?.message ?: "Unexpected schedule projection issue."
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Today view recovery",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                recoveryEpoch++
                                viewModel.retryLoadState()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Retry Recovery")
                        }
                        OutlinedButton(
                            onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Open Time Block")
                        }
                    }
                }
            }
        }
        return
    }

    val progression = remember(appState.ev) { XpAndStreakEngine.computeProgression(appState.ev) }

    var routineFilter by rememberSaveable { mutableStateOf("all") }
    var expandHabits by rememberSaveable { mutableStateOf(false) }
    var showAllRecovery by rememberSaveable { mutableStateOf(false) }
    var showCompletedToday by rememberSaveable { mutableStateOf(false) }
    var showMoreToday by rememberSaveable { mutableStateOf(false) }
    var showEditChecklist by remember { mutableStateOf(false) }
    var frictionTarget by remember { mutableStateOf<Triple<String, String, String?>?>(null) }
    var showHorizonDialog by remember { mutableStateOf(false) }
    var horizonToEdit by remember { mutableStateOf<FutureHorizonPlan?>(null) }
    var showContractDialog by remember { mutableStateOf(false) }
    var showRecallAnswer by remember { mutableStateOf(false) }

    val allHabits = remember(appState.nodes) {
        appState.nodes.filter { it.p != "0" && it.isArchived != true }
    }
    val filteredHabits = remember(cmd.visibleHabitsCapped, routineFilter) {
        if (routineFilter == "all") cmd.visibleHabitsCapped else cmd.visibleHabitsCapped.filter { (it.routineTime ?: "anytime") == routineFilter }
    }

    val isDoneToday: (String) -> Boolean = { id -> appState.ev.any { it.n == id && it.d == today } }
    val habitCountToday: (String) -> Int = { id -> appState.ev.filter { it.n == id && it.d == today }.sumOf { it.c } }

    val focusHabit = remember(cmd.visibleHabits, appState.ev) {
        cmd.visibleHabits.firstOrNull { !isDoneToday(it.id) } ?: cmd.visibleHabits.firstOrNull()
    }
    val todayVirtueCount = remember(appState.virtueRecords, today) {
        appState.virtueRecords.orEmpty().firstOrNull { it.date == today }?.virtues?.values?.count { it } ?: 0
    }
    val userName = remember(appState.userSettings) {
        appState.userSettings?.get("name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
    }
    val hour = remember { LocalTime.now().hour }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    } + (if (userName != null) ", $userName" else "")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Alarm Health Alert Banner (shown whenever critical alarm checks fail)
        if (!alarmHealth.allCriticalReady) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) {
                            viewModel.selectRemindersSubTab("health")
                            onNavigate(SanctuaryRoute.REMINDERS)
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Alarm Health Check needs attention, open fixes"
                        },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = "Alarm Health Check (${alarmHealth.passedChecksCount}/${alarmHealth.totalChecksCount})",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "One or more phone alarm settings need attention so alerts never ring silently.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.selectRemindersSubTab("health")
                                onNavigate(SanctuaryRoute.REMINDERS)
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Fix Now")
                        }
                    }
                }
            }
        }

        // 1. Unified Low-Energy / MVD Banner
        if (cmd.lowEnergyMode) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Low-Energy / MVD Active",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Surfacing only your essential stones (${cmd.visibleHabitsCapped.size} practices, compact timeline).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.toggleMvdMode() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Exit Low-Energy")
                        }
                    }
                }
            }
        }

        // 2. Comeback Bonus Card
        if (appState.comebackBonus?.pending == true) {
            val cb = appState.comebackBonus!!
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Welcome Back Boost (${cb.missedDays}d gap)", fontWeight = FontWeight.SemiBold)
                            Text(cb.welcomeMessage, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = { viewModel.claimComebackBonus() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Claim +${cb.bonusXp} XP")
                        }
                    }
                }
            }
        }

        // 3. Hero Greeting & Adaptive Immediate Orientation
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = style.warmSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .semantics { heading() }
                        ) {
                            val dateFmt = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d")) }
                            Text(
                                text = "$dateFmt • Lv.${progression.level} ${progression.rankTitle}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = cmd.stateHeadline,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = cmd.stateSubcopy,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = style.amberAccent, modifier = Modifier.size(16.dp))
                                Text("${appState.dailyThreeStreak.cur}d streak", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.amberAccent)
                            }
                        }
                    }

                    // Daily Focus quick-win card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "DAILY FOCUS STONE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = focusHabit?.n ?: "Add a daily practice to anchor today",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!focusHabit?.ifThenAnchor.isNullOrBlank()) {
                                    Text(
                                        text = "Cue: ${focusHabit?.ifThenAnchor}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val focusDone = focusHabit != null && isDoneToday(focusHabit.id)
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(role = Role.Button) {
                                        if (focusHabit != null) {
                                            haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                                            viewModel.toggleHabit(focusHabit.id, 20)
                                        } else {
                                            viewModel.setQuickAddOpen(true)
                                        }
                                    }
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = if (focusHabit != null) {
                                            if (focusDone) "Undo ${focusHabit.n}" else "Complete Daily Focus ${focusHabit.n}"
                                        } else {
                                            "Quick add daily focus stone"
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (focusDone) CairnSuccessEmerald else MaterialTheme.colorScheme.primary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = when {
                                            focusHabit == null -> Icons.Default.Add
                                            focusDone -> Icons.Default.Check
                                            else -> Icons.AutoMirrored.Filled.ArrowForward
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Rest-Day Shield strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rest-Day Shields: ${appState.restDayTokens}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { viewModel.useRestDayToken() },
                            enabled = appState.restDayTokens > 0 && today !in appState.usedRestDays,
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (today in appState.usedRestDays) "Protected Today" else "Use Shield")
                        }
                    }
                }
            }
        }

        // 4. Layered Immediate Today Schedule (Happening Now, Up Next, Recovery, Planned, Unscheduled, Completed, Empty)
        item {
            SanctuarySectionCard(
                title = "TODAY'S EXECUTION",
                actionLabel = "Open Agenda",
                onAction = { onNavigate(SanctuaryRoute.TIME_BLOCK) }
            ) {
                // Status pills row
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScheduleStatusPill(text = "${cmd.quickStats.openBlocks} open")
                    ScheduleStatusPill(text = "${cmd.completedBlocks.size} done")
                    if (cmd.recoveryBlocks.isNotEmpty()) {
                        ScheduleStatusPill(text = "${cmd.recoveryBlocks.size} recovery")
                    }
                    if (cmd.dueRecallCount > 0) {
                        ScheduleStatusPill(text = "${cmd.dueRecallCount} recall due")
                    }
                }

                // 4a. Happening Now
                if (cmd.nowBlock != null) {
                    val nowEntry = cmd.nowBlock
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "HAPPENING NOW",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = nowEntry.derived.timeRangeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = nowEntry.block.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${nowEntry.derived.durationMinutes}m • ${nowEntry.block.category} • ${nowEntry.derived.stateLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.toggleCompleteTimeBlock(nowEntry.block.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Complete")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.pauseTimeBlock(nowEntry.block.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pause")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.openFocusSession(nowEntry.block.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Focus Timer")
                                }
                                OutlinedButton(
                                    onClick = {
                                        frictionTarget = Triple(
                                            nowEntry.block.id,
                                            nowEntry.block.title,
                                            nowEntry.block.scheduledTime
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Friction")
                                }
                            }
                        }
                    }
                }

                // 4b. Up Next
                if (cmd.nextBlock != null) {
                    val nextEntry = cmd.nextBlock
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "UP NEXT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = nextEntry.derived.timeRangeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = nextEntry.block.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${nextEntry.derived.durationMinutes}m • ${nextEntry.block.category} • ${nextEntry.derived.stateLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (nextEntry.derived.isPaused) {
                                            viewModel.resumeTimeBlock(nextEntry.block.id)
                                        } else {
                                            viewModel.startTimeBlock(nextEntry.block.id)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (nextEntry.derived.isPaused) "Resume" else "Start")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.toggleCompleteTimeBlock(nextEntry.block.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Complete")
                                }
                            }
                        }
                    }
                }

                // 4c. Needs Recovery (missed or paused blocks, gentle non-punitive recovery)
                if (cmd.recoveryBlocks.isNotEmpty()) {
                    val visibleRecovery = if (showAllRecovery) {
                        cmd.recoveryBlocks
                    } else {
                        cmd.recoveryBlocks.take(2)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "NEEDS RECOVERY (${cmd.recoveryBlocks.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            visibleRecovery.forEach { recEntry ->
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${recEntry.block.title} (${recEntry.derived.timeRangeLabel})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                viewModel.rescheduleTimeBlock(
                                                    recEntry.block.id,
                                                    RescheduleTarget.Recover15m(todayStr = today, nowMinutes = nowMinutes)
                                                )
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("15m Recover")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.rescheduleTimeBlock(
                                                    recEntry.block.id,
                                                    RescheduleTarget.NextFree(dateStr = today, nowMinutes = nowMinutes, todayStr = today)
                                                )
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Next Open Slot")
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.toggleCompleteTimeBlock(recEntry.block.id) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Done")
                                        }
                                    }
                                }
                            }
                            if (cmd.recoveryBlocks.size > 2) {
                                OutlinedButton(
                                    onClick = { showAllRecovery = !showAllRecovery },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(if (showAllRecovery) "Show Fewer Recovery Items" else "See All ${cmd.recoveryBlocks.size} Recovery Items")
                                }
                            }
                        }
                    }
                }

                // 4d. Planned Today (remaining scheduled blocks)
                if (cmd.plannedBlocks.isNotEmpty()) {
                    val plannedCap = if (cmd.lowEnergyMode) 2 else 3
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PLANNED TODAY (${cmd.plannedBlocks.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        cmd.plannedBlocks.take(plannedCap).forEach { entry ->
                            PlannedTodayRow(
                                entry = entry,
                                onComplete = { viewModel.toggleCompleteTimeBlock(entry.block.id) },
                                onStart = { viewModel.startTimeBlock(entry.block.id) }
                            )
                        }
                        if (cmd.plannedBlocks.size > plannedCap) {
                            OutlinedButton(
                                onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("See more in Agenda (${cmd.plannedBlocks.size - plannedCap} more)")
                            }
                        }
                    }
                }

                // 4e. Unscheduled pool quick slot placement
                if (cmd.unscheduledBlocks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "UNSCHEDULED (${cmd.unscheduledBlocks.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        cmd.unscheduledBlocks.take(2).forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(item.block.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text("${item.derived.durationMinutes}m • Unscheduled", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.rescheduleTimeBlock(
                                                item.block.id,
                                                RescheduleTarget.NextFree(dateStr = today, nowMinutes = nowMinutes, todayStr = today)
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Schedule")
                                    }
                                }
                            }
                        }
                    }
                }

                // 4f. Explicit Empty & Calm All-Done States
                if (cmd.scheduleStatus == TodayScheduleStatus.EMPTY) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CairnMark(
                                    size = 40.dp,
                                    emberTopStone = true,
                                    isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f,
                                    description = "Cairn"
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "No time blocks planned yet",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Start with one concrete stone for today or capture a quick block.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Plan a Block")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.setQuickAddOpen(true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Quick Add")
                                }
                            }
                        }
                    }
                } else if (cmd.scheduleStatus == TodayScheduleStatus.ALL_DONE) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = CairnSuccessEmerald)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "All scheduled blocks completed",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Rest, protect your evening, or add another block only if useful.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 4g. Collapsible Completed Today section with Reopen support
                if (cmd.completedBlocks.isNotEmpty()) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button) { showCompletedToday = !showCompletedToday }
                            .semantics {
                                role = Role.Button
                                contentDescription = "Completed today (${cmd.completedBlocks.size})"
                                stateDescription = if (showCompletedToday) "Expanded" else "Collapsed"
                            }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Completed today (${cmd.completedBlocks.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showCompletedToday) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }
                    if (showCompletedToday) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            cmd.completedBlocks.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = item.block.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = TextDecoration.LineThrough
                                        )
                                        Text(
                                            text = item.derived.timeRangeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.toggleCompleteTimeBlock(item.block.id) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Reopen")
                                    }
                                }
                            }
                        }
                    }
                }

                // 4h. Compact Recall Due & Next Cue Strip
                HorizontalDivider()
                val nextRem = activeReminders.firstOrNull()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { onNavigateGrowth(GrowthHub.RECALL) }
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                contentDescription = "Feynman Recall: ${cmd.dueRecallCount} due"
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Recall due", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (cmd.dueRecallCount > 0) "${cmd.dueRecallCount} ready" else "Caught up",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { onNavigate(SanctuaryRoute.REMINDERS) }
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                contentDescription = "Next alert or cue: ${nextRem?.title ?: "None active"}"
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Next cue", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = nextRem?.title ?: "Configure alarms",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 5. Primary Life System Command Card
        item {
            TodaysPrimaryLifeSystemCard(
                appState = appState,
                today = today,
                viewModel = viewModel,
                onOpenSystemsHub = { onNavigateGrowth(GrowthHub.SYSTEMS) },
                onLogFriction = { id, name -> frictionTarget = Triple(id, name, null) },
                onOpenTimeBlocking = { onNavigate(SanctuaryRoute.TIME_BLOCK) }
            )
        }

        // 6. Phone-First Quick Access 2x3 Tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickShortcutItem(
                        label = "Time Block",
                        subtitle = "${cmd.quickStats.openBlocks} open",
                        icon = Icons.Default.Schedule,
                        tint = CairnFocusOrangeDeep,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(SanctuaryRoute.TIME_BLOCK) }
                    QuickShortcutItem(
                        label = "Life Systems",
                        subtitle = "${cmd.quickStats.activeSystems} active",
                        icon = Icons.Default.Spa,
                        tint = CairnShortcutAmber,
                        modifier = Modifier.weight(1f)
                    ) { onNavigateGrowth(GrowthHub.SYSTEMS) }
                    QuickShortcutItem(
                        label = "Recall",
                        subtitle = "${cmd.quickStats.dueRecall} due",
                        icon = Icons.Default.Psychology,
                        tint = CairnShortcutIris,
                        modifier = Modifier.weight(1f)
                    ) { onNavigateGrowth(GrowthHub.RECALL) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickShortcutItem(
                        label = "Reflect",
                        subtitle = "${cmd.quickStats.journalTodayCount} today",
                        icon = Icons.Default.Edit,
                        tint = CairnShortcutGold,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(SanctuaryRoute.REFLECT) }
                    QuickShortcutItem(
                        label = "Mind Map",
                        subtitle = "${cmd.quickStats.mindMapNodes} stones",
                        icon = Icons.Default.Hub,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    ) { onNavigateGrowth(GrowthHub.MINDMAP) }
                    QuickShortcutItem(
                        label = "Alerts",
                        subtitle = "${cmd.quickStats.pendingAlerts} active",
                        icon = Icons.Default.Notifications,
                        tint = CairnShortcutEmerald,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(SanctuaryRoute.REMINDERS) }
                }
            }
        }

        // 6b. Declarative Plugin Today Quick-Action Slot
        item {
            SanctuarySectionCard(
                title = "PLUGINS & VISUAL BUILDER (${todayPluginSlotItems.size} active)",
                actionLabel = "Manage Plugins",
                onAction = { onNavigate(SanctuaryRoute.PLUGINS) }
            ) {
                if (todayPluginSlotItems.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onNavigate(SanctuaryRoute.PLUGINS) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Load .bloomplugin") }
                        OutlinedButton(
                            onClick = { onNavigate(SanctuaryRoute.PLUGIN_EDITOR) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Visual Builder") }
                    }
                } else {
                    todayPluginSlotItems.forEach { (record, render) ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${record.displayName} • v${record.activeVersion}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                OutlinedButton(
                                    onClick = {
                                        viewModel.openPluginRunner(record.pluginId)
                                        onNavigate(SanctuaryRoute.PLUGIN_DETAIL)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Open Full") }
                            }
                            PluginDeclarativeRenderer(
                                pluginId = record.pluginId,
                                renderResult = render,
                                initialValues = render.resolvedVariables,
                                onExecuteAction = { nodeId, inputs, cancelled ->
                                    viewModel.executePluginNodeAction(
                                        pluginId = record.pluginId,
                                        nodeId = nodeId,
                                        formInputs = inputs,
                                        cancelled = cancelled,
                                        onNavigateRoute = { r -> onNavigate(r) }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 7. Progressive Disclosure: "More for today"
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(role = Role.Button) { showMoreToday = !showMoreToday }
                    .semantics {
                        role = Role.Button
                        contentDescription = "More for today: Habits, Pillars, Spaced Repetition, Routines, Contracts, Horizons, and Virtues"
                        stateDescription = if (showMoreToday) "Expanded" else "Collapsed"
                    },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "More for today",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${cmd.visibleHabitsCapped.size} practices • ${cmd.activePillars.size} pillars • ${cmd.dueLearnedItems.size} SM-2 cards • ${appState.routines.size} routines",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (showMoreToday) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        if (showMoreToday) {
            // 7a. Pillar Progress Rings
            item {
                SanctuarySectionCard(
                    title = "PILLARS & DAILY THREE",
                    actionLabel = "All Domains",
                    onAction = { onNavigateGrowth(GrowthHub.DOMAINS) }
                ) {
                    if (cmd.activePillars.isEmpty()) {
                        Text(
                            text = "No pillars added yet. Open Domains to set up your core life areas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            cmd.activePillars.forEach { pillar ->
                                val directDone = isDoneToday(pillar.id)
                                val subs = allHabits.filter { it.p == pillar.id }
                                val pct = when {
                                    directDone -> 100
                                    subs.isNotEmpty() -> ((subs.count { isDoneToday(it.id) } * 100f) / subs.size).roundToInt()
                                    else -> 0
                                }
                                val ringColor = parseHexColorOrNull(pillar.color) ?: MaterialTheme.colorScheme.primary
                                PillarProgressRingChip(
                                    pillar = pillar,
                                    percent = pct,
                                    done = directDone,
                                    ringColor = ringColor,
                                    onClick = {
                                        haptic.performIfEnabled(style.hapticsEnabled)
                                        viewModel.togglePillar(pillar.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 7b. Daily Habit Checklist (4 kinds: check, count, quit, step slider)
            item {
                val doneCnt = filteredHabits.count { isDoneToday(it.id) }
                SanctuarySectionCard(
                    title = "DAILY PRACTICES ($doneCnt/${filteredHabits.size})",
                    actionLabel = "Customize",
                    onAction = { showEditChecklist = true }
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all", "morning", "afternoon", "evening", "anytime").forEach { rt ->
                            FilterChip(
                                selected = routineFilter == rt,
                                onClick = { routineFilter = rt },
                                label = { Text(rt.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                            )
                        }
                    }
                    val displayed = if (expandHabits) filteredHabits else filteredHabits.take(6)
                    if (displayed.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CairnMark(
                                size = 40.dp,
                                emberTopStone = true,
                                isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f,
                                description = "Cairn"
                            )
                            Text(
                                text = "Nothing stacked for this filter yet. Add one small practice.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    displayed.forEach { habit ->
                        val checked = isDoneToday(habit.id)
                        val count = habitCountToday(habit.id)
                        val targetGoal = remember(habit) { XpAndStreakEngine.getGoalForDate(habit) }
                        val autoReport = remember(appState.ev, habit.id, today) {
                            HabitAutomaticityAndCbtEngine.computeHabitAutomaticity(appState.ev, habit.id, today)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(habit.e, fontSize = 20.sp)
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = habit.n,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (checked && habit.k != "step") TextDecoration.LineThrough else TextDecoration.None
                                            )
                                            Text(
                                                text = "${autoReport.automaticityPct}% automatic • ${autoReport.phase.label}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            if (!habit.ifThenAnchor.isNullOrBlank()) {
                                                val formattedCue = HabitAutomaticityAndCbtEngine.formatImplementationIntention(
                                                    cue = habit.ifThenAnchor,
                                                    action = habit.n
                                                ).ifBlank { habit.ifThenAnchor }
                                                Text(
                                                    text = "Anchor: $formattedCue",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = { frictionTarget = Triple(habit.id, habit.n, null) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.WarningAmber, contentDescription = "Log Friction", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        when (habit.k) {
                                            "count" -> {
                                                IconButton(
                                                    onClick = { if (count > 0) viewModel.logHabitDelta(habit.id, -1, 0) },
                                                    modifier = Modifier.size(48.dp)
                                                ) { Icon(Icons.Default.Remove, contentDescription = "Decrease") }
                                                Text("$count/$targetGoal", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                                                Button(
                                                    onClick = {
                                                        haptic.performIfEnabled(style.hapticsEnabled)
                                                        viewModel.logHabitDelta(habit.id, 1, 5)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                ) { Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp)) }
                                            }
                                            "quit" -> {
                                                Button(
                                                    onClick = {
                                                        haptic.performIfEnabled(style.hapticsEnabled)
                                                        viewModel.toggleHabit(habit.id, 20)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                        contentColor = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(if (checked) "Clean" else "Stay Clean", fontSize = 11.sp)
                                                }
                                            }
                                            else -> {
                                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                                    Checkbox(
                                                        checked = checked,
                                                        onCheckedChange = {
                                                            haptic.performIfEnabled(style.hapticsEnabled)
                                                            viewModel.toggleHabit(habit.id)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (habit.k == "step") {
                                    val steps = habit.sliderSteps.orEmpty().ifEmpty { listOf("0", "Low", "Med", "High", "Max") }
                                    val currentIdx = (habit.sliderLevel ?: 0).coerceIn(0, steps.lastIndex)
                                    Column {
                                        Text("Level: ${steps[currentIdx]} (${currentIdx + 1}/${steps.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Slider(
                                            value = currentIdx.toFloat(),
                                            onValueChange = { viewModel.setHabitStepLevel(habit.id, it.roundToInt()) },
                                            valueRange = 0f..steps.lastIndex.toFloat().coerceAtLeast(1f),
                                            steps = (steps.size - 2).coerceAtLeast(0)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (filteredHabits.size > 6) {
                        OutlinedButton(
                            onClick = { expandHabits = !expandHabits },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(if (expandHabits) "Show Fewer" else "See All (${filteredHabits.size} habits)")
                        }
                    }
                }
            }

            // 7c. Due Spaced Repetition & Rememorize Deck
            item {
                val topDue = cmd.dueLearnedItems.firstOrNull()
                SanctuarySectionCard(
                    title = "SPACED REPETITION (${cmd.dueLearnedItems.size} cards, ${cmd.rememorizeDueCount} skills due)",
                    actionLabel = "Knowledge Deck",
                    onAction = { onNavigateGrowth(GrowthHub.THINGS_LEARNED) }
                ) {
                    if (topDue == null) {
                        Text("All SM-2 cards caught up today.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("${topDue.emoji ?: "💎"} ${topDue.title}", fontWeight = FontWeight.Bold)
                        if (!topDue.recallPrompt.isNullOrBlank()) {
                            Text("Q: ${topDue.recallPrompt}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (showRecallAnswer) {
                            Text(topDue.recallAnswer ?: topDue.takeaway, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1 to "Again", 3 to "Hard", 4 to "Good", 5 to "Easy").forEach { (grade, lbl) ->
                                    OutlinedButton(
                                        onClick = {
                                            showRecallAnswer = false
                                            viewModel.reviewLearnedItem(topDue.id, grade)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(4.dp)
                                    ) { Text(lbl, fontSize = 11.sp) }
                                }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showRecallAnswer = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Reveal & Grade SM-2", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { onNavigateGrowth(GrowthHub.RECALL) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Feynman Studio", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 7d. Active Routines Runner
            item {
                SanctuarySectionCard(title = "GUIDED ROUTINE RITUALS") {
                    if (appState.routines.isEmpty()) {
                        Text("No routine flows saved yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        appState.routines.forEach { routine ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${routine.icon} ${routine.name}", fontWeight = FontWeight.Bold)
                                    Text("${routine.steps.size} steps • ${routine.targetTime}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = { viewModel.setActiveRoutine(routine) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Start")
                                }
                            }
                        }
                    }
                }
            }

            // 7e. Habit Contracts & Weekly Quests
            item {
                SanctuarySectionCard(
                    title = "CONTRACTS (${appState.habitContracts.size}) & QUESTS (${appState.weeklyQuests.size})",
                    actionLabel = "+ Contract",
                    onAction = { showContractDialog = true }
                ) {
                    appState.habitContracts.take(3).forEach { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${c.targetHabitName} (${c.stakedCoins} coins)", fontWeight = FontWeight.SemiBold)
                                Text("${c.daysCompleted}/${c.targetDays} days • ${c.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (c.status == "active" && today !in c.completedDates) {
                                OutlinedButton(
                                    onClick = { viewModel.checkInContract(c.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Check In") }
                            }
                        }
                    }
                    if (appState.weeklyQuests.isNotEmpty()) HorizontalDivider()
                    appState.weeklyQuests.take(3).forEach { q ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(q.title, fontWeight = FontWeight.SemiBold)
                                Text("${q.currentProgress}/${q.targetCount} • +${q.rewardXp} XP / +${q.rewardCoins} coins", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (q.isCompleted && !q.isClaimed) {
                                Button(
                                    onClick = { viewModel.claimWeeklyQuest(q.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Claim") }
                            } else if (q.isClaimed) {
                                Text("Claimed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // 7f. Future Horizon Plans
            item {
                val plans = appState.futureHorizonPlans.orEmpty()
                SanctuarySectionCard(
                    title = "FUTURE HORIZONS (${plans.size})",
                    actionLabel = "+ Plan Horizon",
                    onAction = {
                        horizonToEdit = null
                        showHorizonDialog = true
                    }
                ) {
                    if (plans.isEmpty()) {
                        Text("Schedule trips, milestones, or walks days ahead with advance alarm ladders.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        plans.forEach { plan ->
                            val daysAway = DateTimeUtils.daysBetween(today, plan.startDate)
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${plan.title} (${if (daysAway >= 0) "In ${daysAway}d" else "${-daysAway}d ago"})", fontWeight = FontWeight.Bold)
                                            Text("${plan.startDate} ${plan.startTime ?: ""} ${plan.location?.let { "• $it" } ?: ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { horizonToEdit = plan; showHorizonDialog = true },
                                                modifier = Modifier.size(48.dp)
                                            ) { Icon(Icons.Default.Edit, contentDescription = "Edit Plan", modifier = Modifier.size(18.dp)) }
                                            IconButton(
                                                onClick = { viewModel.deleteFutureHorizonPlan(plan.id) },
                                                modifier = Modifier.size(48.dp)
                                            ) { Icon(Icons.Default.Delete, contentDescription = "Delete Plan", modifier = Modifier.size(18.dp)) }
                                        }
                                    }
                                    val woop = FocusSessionEngine.buildWoopImplementationIntention(plan.woopOutcome, plan.woopObstacle, plan.woopPlan)
                                    woop.ifThenStatement?.let { stmt ->
                                        Text(stmt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    plan.checklistItems.forEach { chk ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable { viewModel.toggleFutureChecklistItem(plan.id, chk.id) }
                                        ) {
                                            Checkbox(checked = chk.completed, onCheckedChange = { viewModel.toggleFutureChecklistItem(plan.id, chk.id) })
                                            Text(chk.text, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7g. Virtue Ledger & Good Deeds Snapshot
            item {
                SanctuarySectionCard(
                    title = "VIRTUE LEDGER ($todayVirtueCount/13) & GOOD DEEDS",
                    actionLabel = "Reflect & Log",
                    onAction = { onNavigate(SanctuaryRoute.REFLECT) }
                ) {
                    Text(
                        text = "Today's Franklin Virtues: $todayVirtueCount • Good deeds logged: ${appState.goodDeeds.size}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

    if (activeRoutine != null) {
        RoutinePlayerModal(
            routine = activeRoutine!!,
            onDismiss = { viewModel.setActiveRoutine(null) },
            onComplete = { viewModel.completeRoutine(it) }
        )
    }

    if (frictionTarget != null) {
        val (tid, tname, ttime) = frictionTarget!!
        FrictionLogModalDialog(
            taskTitle = tname,
            scheduledTime = ttime,
            onDismiss = { frictionTarget = null },
            onSubmit = { reason, note -> viewModel.logFrictionReason(tid, tname, reason, note) },
            onEnableMvd = {
                if (appState.mvdModeEnabled != true) viewModel.toggleMvdMode()
            }
        )
    }

    if (showEditChecklist) {
        EditDailyChecklistModalDialog(
            habits = allHabits,
            pillars = cmd.activePillars,
            onDismiss = { showEditChecklist = false },
            onUpsertHabit = { viewModel.upsertNodeItem(it) },
            onDeleteHabit = { viewModel.deleteNodeItem(it) }
        )
    }

    if (showHorizonDialog) {
        FutureHorizonEditorDialog(
            initialPlan = horizonToEdit,
            onDismiss = { showHorizonDialog = false; horizonToEdit = null },
            onSave = { viewModel.addFutureHorizonPlan(it) }
        )
    }

    if (showContractDialog) {
        CreateContractDialog(
            habits = allHabits,
            maxCoins = appState.coins,
            onDismiss = { showContractDialog = false },
            onCreate = { id, name, stake, days -> viewModel.createHabitContract(id, name, stake, days) }
        )
    }
}

@Composable
private fun ScheduleStatusPill(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PlannedTodayRow(
    entry: TimelineAgendaEntry,
    onComplete: () -> Unit,
    onStart: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "${entry.block.scheduledTime} • ${entry.block.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.derived.durationMinutes}m • ${entry.block.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onStart,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "Start ${entry.block.title}",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(
                    onClick = onComplete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Complete ${entry.block.title}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutItem(
    label: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "$label, $subtitle"
            },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PillarProgressRingChip(
    pillar: NodeItem,
    percent: Int,
    done: Boolean,
    ringColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "${pillar.n}, $percent percent"
                stateDescription = if (done) "Completed" else "Pending"
            },
        shape = RoundedCornerShape(16.dp),
        color = if (done) ringColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (done) ringColor else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = ringColor.copy(alpha = 0.22f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = (percent / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(pillar.e, fontSize = 14.sp)
            }
            Column {
                Text(pillar.n, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("$percent%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun SanctuarySectionCard(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { heading() }
                )
                if (actionLabel != null && onAction != null) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClick = onAction)
                            .semantics {
                                role = Role.Button
                                contentDescription = actionLabel
                            }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
            content()
        }
    }
}
