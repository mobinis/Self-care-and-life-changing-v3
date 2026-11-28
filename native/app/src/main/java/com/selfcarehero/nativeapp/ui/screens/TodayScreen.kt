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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import androidx.compose.ui.graphics.luminance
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

    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val today = remember { DateTimeUtils.todayStr() }
    val progression = remember(appState.ev) { XpAndStreakEngine.computeProgression(appState.ev) }

    var routineFilter by rememberSaveable { mutableStateOf("all") }
    var expandHabits by rememberSaveable { mutableStateOf(false) }
    var showEditChecklist by remember { mutableStateOf(false) }
    var frictionTarget by remember { mutableStateOf<Triple<String, String, String?>?>(null) }
    var showHorizonDialog by remember { mutableStateOf(false) }
    var horizonToEdit by remember { mutableStateOf<FutureHorizonPlan?>(null) }
    var showContractDialog by remember { mutableStateOf(false) }
    var showRecallAnswer by remember { mutableStateOf(false) }

    val activePillars = remember(appState.nodes) {
        appState.nodes.filter { it.p == "0" && it.isArchived != true }
    }
    val allHabits = remember(appState.nodes) {
        appState.nodes.filter { it.p != "0" && it.isArchived != true }
    }
    val modeHabits = remember(appState) { XpAndStreakEngine.getVisibleHabitsForMode(appState) }
    val visibleHabits = remember(modeHabits, routineFilter) {
        if (routineFilter == "all") modeHabits else modeHabits.filter { (it.routineTime ?: "anytime") == routineFilter }
    }

    val isDoneToday: (String) -> Boolean = { id -> appState.ev.any { it.n == id && it.d == today } }
    val habitCountToday: (String) -> Int = { id -> appState.ev.filter { it.n == id && it.d == today }.sumOf { it.c } }

    val focusHabit = remember(modeHabits, appState.ev) {
        modeHabits.firstOrNull { !isDoneToday(it.id) } ?: modeHabits.firstOrNull()
    }

    val todayBlocks = remember(appState.timeBlocks, today) {
        val list = TimeBlockingEngine.syncTimeBlockingFromAppState(appState).tasks
            .filter { it.date == today && it.inTimeline }
        TimeBlockingEngine.sortTimeBlockTasksChronologically(list)
    }

    val dueLearned = remember(appState.learnedItems, today) {
        SpacedRepetitionEngine.getDueLearnedItems(appState.learnedItems.orEmpty(), today)
    }
    val rememorizeDueCount = remember(appState.nodes) {
        val now = System.currentTimeMillis()
        appState.nodes.count { it.rememorize?.enabled == true && (it.rememorize.nextDue <= now) }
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
        // 0. Alarm Health Alert Banner (shown whenever critical alarm/FSI/volume checks fail)
        if (!alarmHealth.allCriticalReady) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.selectRemindersSubTab("health")
                            onNavigate(SanctuaryRoute.REMINDERS)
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
                                text = "One or more phone alarm settings need attention so alarms never ring silently or late.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.selectRemindersSubTab("health")
                                onNavigate(SanctuaryRoute.REMINDERS)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Fix Now")
                        }
                    }
                }
            }
        }

        // 1. MVD / Low-Energy Banner & Rest-Day Shield
        if (appState.mvdModeEnabled == true || appState.lowEnergyMode) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Minimum Viable Day / Low-Energy Active", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text("Rough day? Do the smallest version and keep the trail.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { viewModel.toggleMvdMode() }) { Text("Exit MVD") }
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
                        Button(onClick = { viewModel.claimComebackBonus() }) {
                            Text("Claim +${cb.bonusXp} XP")
                        }
                    }
                }
            }
        }

        // 3. Daily Greeting & Focus Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = style.warmSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val dateFmt = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d")) }
                            Text(
                                text = "$dateFmt • Lv.${progression.level} ${progression.rankTitle}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(greeting, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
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

                    // Calm Cairn Daily Focus Card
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
                                    "DAILY FOCUS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = focusHabit?.n ?: "Complete 3 key pillars & stay consistent",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!focusHabit?.ifThenAnchor.isNullOrBlank()) {
                                    Text(
                                        "Anchor: ${focusHabit?.ifThenAnchor}",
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
                                    .clickable {
                                        if (focusHabit != null) {
                                            haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                                            viewModel.toggleHabit(focusHabit.id, 20)
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (focusDone) CairnSuccessEmerald else MaterialTheme.colorScheme.primary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (focusDone) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Complete Daily Focus",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Rest-Day Shield quick action strip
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.useRestDayToken() },
                                enabled = appState.restDayTokens > 0 && today !in appState.usedRestDays,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (today in appState.usedRestDays) "Protected Today" else "Use Shield", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // 4. Primary Life System Command Card (What matters today)
        item {
            TodaysPrimaryLifeSystemCard(
                appState = appState,
                today = today,
                viewModel = viewModel,
                onOpenSystemsHub = { onNavigateGrowth(GrowthHub.SYSTEMS) },
                onLogFriction = { id, name -> frictionTarget = Triple(id, name, null) }
            )
        }

        // 4b. 5 Quick Access Shortcuts
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickShortcutItem("Tasks", Icons.Default.Check, CairnShortcutAmber, Modifier.weight(1f)) { viewModel.setQuickAddOpen(true) }
                QuickShortcutItem("Schedule", Icons.Default.Schedule, CairnFocusOrangeDeep, Modifier.weight(1f)) { onNavigate(SanctuaryRoute.TIME_BLOCK) }
                QuickShortcutItem("Goals", Icons.Default.Flag, CairnShortcutGold, Modifier.weight(1f)) { onNavigate(SanctuaryRoute.GROWTH) }
                QuickShortcutItem("Learn", Icons.Default.Book, CairnShortcutIris, Modifier.weight(1f)) { onNavigateGrowth(GrowthHub.RECALL) }
                QuickShortcutItem("Alerts", Icons.Default.Notifications, CairnShortcutEmerald, Modifier.weight(1f)) { onNavigate(SanctuaryRoute.REMINDERS) }
            }
        }

        // 5. Pillar Progress Rings
        item {
            SanctuarySectionCard(
                title = "PILLARS & DAILY THREE",
                actionLabel = "All Domains",
                onAction = { onNavigateGrowth(GrowthHub.DOMAINS) }
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    activePillars.forEach { pillar ->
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

        // 6. Next Up Reminder Card
        item {
            val nextRem = activeReminders.firstOrNull()
            val adv = appState.advancedReminders.orEmpty().firstOrNull { it.status == "pending" }
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onNavigate(SanctuaryRoute.REMINDERS) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NEXT UP • ${nextRem?.dueTimeLabel ?: adv?.let { "Scheduled" } ?: "Alarms & Reminders"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = nextRem?.title ?: adv?.title ?: "Configure multi-day & hard lockscreen alarms",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Reminders", modifier = Modifier.size(18.dp))
                }
            }
        }

        // 7. Daily Habit Checklist (4 kinds: check, count, quit, step slider)
        item {
            val doneCnt = visibleHabits.count { isDoneToday(it.id) }
            SanctuarySectionCard(
                title = "DAILY HABITS ($doneCnt/${visibleHabits.size})",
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
                val displayed = if (expandHabits) visibleHabits else visibleHabits.take(6)
                if (displayed.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CairnMark(
                            size = 44.dp,
                            emberTopStone = true,
                            isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f,
                            description = "Cairn"
                        )
                        Text(
                            text = "Nothing stacked yet. Add one small stone.",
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
                                        if (autoReport.singleMissResilient && autoReport.scienceNote.contains("Missing 1 day", ignoreCase = true)) {
                                            Text(
                                                text = autoReport.scienceNote,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { frictionTarget = Triple(habit.id, habit.n, null) }
                                    ) {
                                        Icon(Icons.Default.WarningAmber, contentDescription = "Log Friction", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    when (habit.k) {
                                        "count" -> {
                                            IconButton(
                                                onClick = { if (count > 0) viewModel.logHabitDelta(habit.id, -1, 0) }
                                            ) { Icon(Icons.Default.Remove, contentDescription = "Decrease") }
                                            Text("$count/$targetGoal", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                                            Button(
                                                onClick = {
                                                    haptic.performIfEnabled(style.hapticsEnabled)
                                                    viewModel.logHabitDelta(habit.id, 1, 5)
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) { Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp)) }
                                        }
                                        "quit" -> {
                                            Button(
                                                onClick = {
                                                    haptic.performIfEnabled(style.hapticsEnabled)
                                                    viewModel.toggleHabit(habit.id, 20)
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                    contentColor = if (checked) Color.White else MaterialTheme.colorScheme.onSurface
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(if (checked) "Clean ✓" else "Stay Clean", fontSize = 11.sp)
                                            }
                                        }
                                        else -> {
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
                if (visibleHabits.size > 6) {
                    OutlinedButton(onClick = { expandHabits = !expandHabits }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (expandHabits) "Show Fewer" else "See All (${visibleHabits.size} habits)")
                    }
                }
            }
        }

        // 8. Today's Timeline Preview
        item {
            val doneBlocks = todayBlocks.count { it.completed || it.outcome == "completed" }
            SanctuarySectionCard(
                title = "TODAY'S TIMELINE ($doneBlocks/${todayBlocks.size})",
                actionLabel = "Open Time Block",
                onAction = { onNavigate(SanctuaryRoute.TIME_BLOCK) }
            ) {
                if (todayBlocks.isEmpty()) {
                    Text("No blocks scheduled yet for today.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add first block")
                    }
                } else {
                    todayBlocks.take(4).forEach { block ->
                        val isDone = block.completed || block.outcome == "completed"
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${block.scheduledTime} • ${block.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text("${block.estimatedDurationMinutes}m • ${block.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!isDone) {
                                Row {
                                    IconButton(onClick = { frictionTarget = Triple(block.id, block.title, block.scheduledTime) }) {
                                        Icon(Icons.Default.WarningAmber, contentDescription = "Friction", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        viewModel.completeTimeBlockWithCheckIn(block.id, "completed", block.estimatedDurationMinutes, block.title, null, null)
                                    }) {
                                        Icon(Icons.Default.Check, contentDescription = "Complete block", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            } else {
                                Text("Done ✓", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 9. Due Spaced Repetition & Rememorize Deck
        item {
            val topDue = dueLearned.firstOrNull()
            SanctuarySectionCard(
                title = "SPACED REPETITION (${dueLearned.size} cards, $rememorizeDueCount skills due)",
                actionLabel = "Knowledge Deck",
                onAction = { onNavigateGrowth(GrowthHub.THINGS_LEARNED) }
            ) {
                if (topDue == null) {
                    Text("All SM-2 cards caught up today!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(4.dp)
                                ) { Text(lbl, fontSize = 11.sp) }
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showRecallAnswer = true }, modifier = Modifier.weight(1f)) {
                                Text("Reveal & Grade SM-2", fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = { onNavigateGrowth(GrowthHub.RECALL) }) {
                                Text("Feynman Studio", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 10. Active Routines Runner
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
                            Button(onClick = { viewModel.setActiveRoutine(routine) }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Start")
                            }
                        }
                    }
                }
            }
        }

        // 11. Habit Contracts & Weekly Quests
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
                            OutlinedButton(onClick = { viewModel.checkInContract(c.id) }) { Text("Check In") }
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
                            Button(onClick = { viewModel.claimWeeklyQuest(q.id) }) { Text("Claim") }
                        } else if (q.isClaimed) {
                            Text("Claimed ✓", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // 12. Future Horizon Plans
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
                    Text("Schedule trips, milestones, or walks days/months ahead with advance alarm ladders.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                        IconButton(onClick = { horizonToEdit = plan; showHorizonDialog = true }) { Icon(Icons.Default.Edit, contentDescription = "Edit Plan", modifier = Modifier.size(18.dp)) }
                                        IconButton(onClick = { viewModel.deleteFutureHorizonPlan(plan.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete Plan", modifier = Modifier.size(18.dp)) }
                                    }
                                }
                                val woop = FocusSessionEngine.buildWoopImplementationIntention(plan.woopOutcome, plan.woopObstacle, plan.woopPlan)
                                woop.ifThenStatement?.let { stmt ->
                                    Text(stmt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                plan.checklistItems.forEach { chk ->
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { viewModel.toggleFutureChecklistItem(plan.id, chk.id) }) {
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

        // 13. Virtue Ledger & Good Deeds Snapshot
        item {
            SanctuarySectionCard(
                title = "VIRTUE LEDGER ($todayVirtueCount/13) & GOOD DEEDS",
                actionLabel = "Reflect & Log",
                onAction = { onNavigate(SanctuaryRoute.REFLECT) }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Today's Franklin Virtues: $todayVirtueCount • Good deeds logged: ${appState.goodDeeds.size}", style = MaterialTheme.typography.bodySmall)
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
            pillars = activePillars,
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
private fun QuickShortcutItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        modifier = Modifier.clickable(onClick = onClick),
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
        shape = RoundedCornerShape(20.dp),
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
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (actionLabel != null && onAction != null) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onAction)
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
