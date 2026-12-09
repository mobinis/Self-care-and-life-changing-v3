package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.RoutineFlow
import com.selfcarehero.nativeapp.domain.RoutineStep
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimelineAgendaEntry
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.UnscheduledAgendaItem
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit = { hub ->
        viewModel.selectGrowthHub(hub)
        onNavigate(SanctuaryRoute.GROWTH)
    },
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val alarmHealth by viewModel.alarmHealth.collectAsState()
    val pluginRegistry by viewModel.pluginRegistry.collectAsState()

    val today = remember { DateTimeUtils.todayStr() }
    val dateFmt = remember(today) {
        runCatching {
            LocalDate.parse(today).format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
        }.getOrDefault(today)
    }

    var nowMinutes by remember {
        mutableIntStateOf(LocalTime.now().hour * 60 + LocalTime.now().minute)
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMinutes = LocalTime.now().hour * 60 + LocalTime.now().minute
        }
    }

    val activeAlertsCount = remember(appState.rm, appState.multiDayAlarms) {
        appState.rm.count { it.active != false } +
            appState.multiDayAlarms.orEmpty().count { it.enabled }
    }
    val cmd = remember(appState, today, nowMinutes, activeAlertsCount) {
        TodayNavigationEngine.buildTodayCommandCenterState(
            state = appState,
            todayStr = today,
            nowMinutes = nowMinutes,
            activeAlertsCount = activeAlertsCount
        )
    }
    val progression = remember(appState.ev) {
        XpAndStreakEngine.computeProgression(appState.ev)
    }
    val comebackOffer = appState.comebackBonus?.takeIf { it.pending }

    var showMoreForToday by rememberSaveable { mutableStateOf(false) }
    var showAllRecovery by rememberSaveable { mutableStateOf(false) }
    var showCompletedBlocks by rememberSaveable { mutableStateOf(false) }
    var showCompletedHabits by rememberSaveable { mutableStateOf(true) }

    var showQuickAddModal by rememberSaveable { mutableStateOf(false) }
    var frictionTarget by remember { mutableStateOf<Triple<String, String, String?>?>(null) }
    var showHorizonModal by rememberSaveable { mutableStateOf(false) }
    var editingHorizonPlan by remember { mutableStateOf<FutureHorizonPlan?>(null) }
    var showBreathModal by rememberSaveable { mutableStateOf(false) }
    var activeRoutine by remember { mutableStateOf<RoutineFlow?>(null) }
    var confirmDeleteHorizonId by remember { mutableStateOf<String?>(null) }
    var showOemGuide by rememberSaveable { mutableStateOf(false) }

    val defaultMorningRoutine = remember {
        RoutineFlow(
            id = "morning-ground",
            name = "Morning Grounding Flow",
            icon = "🌅",
            targetTime = "morning",
            description = "Hydrate, take three mindful breaths, and commit to your smallest daily step.",
            steps = listOf(
                RoutineStep("r1", "Glass of water", 45, null, "💧", "Hydrate cleanly before screens"),
                RoutineStep("r2", "Three slow breaths", 45, null, "🌬️", "4s inhale, 6s exhale"),
                RoutineStep("r3", "First minimum step", 60, null, "🪨", "Commit to your smallest daily focus")
            )
        )
    }
    val primaryRoutine = remember(appState.routines, defaultMorningRoutine) {
        appState.routines.firstOrNull() ?: defaultMorningRoutine
    }

    val presetKey = appState.themePersonalization?.activePreset
        ?: appState.themePersonalization?.preset
        ?: prefs.stylePreset
    val focusPresetName = when {
        presetKey.contains("amber", ignoreCase = true) || presetKey.contains("warm", ignoreCase = true) -> "Warm Focus"
        presetKey.contains("slate", ignoreCase = true) -> "Slate Focus"
        presetKey.contains("sage", ignoreCase = true) -> "Sage Focus"
        else -> "Ink & Ember"
    }

    val hour = nowMinutes / 60
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    val habits = cmd.visibleHabits
    val habitCountsToday = remember(appState.ev, today) {
        appState.ev
            .filter { it.d == today }
            .groupBy { it.n }
            .mapValues { (_, list) -> list.sumOf { it.c } }
    }
    val habitsDoneCount = habits.count { h -> (habitCountsToday[h.id] ?: 0) >= h.g }
    val latestJournalToday = remember(appState.jr, today) {
        appState.jr.firstOrNull { it.d == today }
    }
    val latestJournalOverall = latestJournalToday ?: appState.jr.firstOrNull()
    val isRestDayActive = today in appState.usedRestDays

    val tbCats = remember(appState.customCategories) {
        (appState.customCategories.orEmpty() + TimeBlockingEngine.DEFAULT_CATEGORY_REGISTRY).distinctBy { it.id }
    }

    val nextReminder = remember(appState.multiDayAlarms, appState.rm) {
        val multi = appState.multiDayAlarms.orEmpty()
            .filter { it.enabled && it.times.isNotEmpty() }
            .sortedBy { it.times.firstOrNull() ?: "99:99" }
            .firstOrNull()
        val leg = appState.rm
            .filter { it.active != false }
            .sortedBy { it.tm }
            .firstOrNull()
        when {
            multi != null && leg != null -> {
                val mTime = multi.times.firstOrNull() ?: "09:00"
                if (mTime <= leg.tm) multi.label.ifBlank { "Alarm" } to mTime
                else leg.n.ifBlank { "Reminder" } to leg.tm
            }
            multi != null -> multi.label.ifBlank { "Alarm" } to (multi.times.firstOrNull() ?: "09:00")
            leg != null -> leg.n.ifBlank { "Reminder" } to leg.tm
            else -> null
        }
    }

    val activeTimerSession = appState.activeTimeBlockTimer?.takeIf { it.phase != "ended" }
    val activeTimerSnap = activeTimerSession?.let { TimeBlockTimerEngine.computeSnapshot(it) }
    val enabledPlugins = remember(pluginRegistry) {
        pluginRegistry.filter { it.lifecycleState == PluginLifecycleState.ENABLED.id }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // 1. Contextual Banners (Ink & Ember flat cards)
        if (!alarmHealth.allCriticalReady) {
            item(key = "alarm-banner") {
                CairnCard(
                    color = style.dangerSoft,
                    borderColor = style.danger.copy(alpha = 0.45f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            CairnIcons.AlertTriangle,
                            contentDescription = "Alarm attention",
                            tint = style.danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Alarm Reliability Attention Needed",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    Text(
                        text = "${alarmHealth.passedChecksCount}/${alarmHealth.totalChecksCount} checks passing · ${alarmHealth.lastResultSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.selectRemindersSubTab("health")
                                onNavigate(SanctuaryRoute.REMINDERS)
                            },
                            containerColor = style.danger,
                            contentColor = style.onEmber,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Fix Alarm Health", style = MaterialTheme.typography.labelMedium)
                        }
                        CairnSecondaryButton(
                            onClick = { showOemGuide = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Device Guide", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (cmd.lowEnergyMode) {
            item(key = "low-energy-banner") {
                CairnCard(
                    color = style.emberSoft,
                    borderColor = style.ember.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                CairnIcons.Sparkles,
                                contentDescription = null,
                                tint = style.emberText,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (appState.mvdModeEnabled == true) "Minimum Viable Day active" else "Low-Energy mode active",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    text = "Keeping scope focused on essentials only.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }
                        CairnSecondaryButton(
                            onClick = {
                                if (appState.mvdModeEnabled == true) viewModel.toggleMvdMode()
                                else viewModel.exitLowEnergyMode()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Turn Off", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (comebackOffer != null) {
            item(key = "welcome-back-banner") {
                CairnCard(
                    color = style.okSoft,
                    borderColor = style.ok.copy(alpha = 0.35f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(CairnIcons.Heart, contentDescription = null, tint = style.ok, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Welcome back (${comebackOffer.missedDays}d away)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    Text(
                        text = comebackOffer.welcomeMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    CairnPrimaryButton(
                        onClick = { viewModel.claimComebackBonus() },
                        containerColor = style.ok,
                        contentColor = style.onEmber,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Claim +${comebackOffer.bonusXp} XP & +${comebackOffer.bonusCoins} Coins",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // 2. Greeting & Focus Command Card
        item(key = "command-center") {
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                CairnIcons.Calendar,
                                contentDescription = null,
                                tint = style.emberText,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$dateFmt · $focusPresetName · Lv.${progression.level} ${progression.rankTitle}".uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "$greeting — ${cmd.stateHeadline}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = cmd.stateSubcopy,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    CairnSunkenBox(
                        cornerRadius = style.controlCorner,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                CairnIcons.Flame,
                                contentDescription = "Streak",
                                tint = style.ember,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${appState.dailyThreeStreak.cur}d",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = CairnMonoFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                        }
                    }
                }

                if (activeTimerSession != null && activeTimerSnap != null) {
                    CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.Timer, contentDescription = null, tint = style.emberText, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${activeTimerSnap.phaseLabel} · ${activeTimerSnap.formattedRemaining}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            CairnSecondaryButton(
                                onClick = { viewModel.openFocusSession(activeTimerSession.linkedBlockId) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Open Timer", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // 3. Today's Primary Life System Card
        item(key = "primary-life-system") {
            TodaysPrimaryLifeSystemCard(
                appState = appState,
                today = today,
                viewModel = viewModel,
                onOpenSystemsHub = { onNavigateGrowth(GrowthHub.SYSTEMS) },
                onLogFriction = { id, name -> frictionTarget = Triple(id, name, null) },
                onOpenTimeBlocking = { onNavigate(SanctuaryRoute.TIME_BLOCK) }
            )
        }

        // 4. Immediate Context Agenda
        item(key = "immediate-context") {
            SanctuarySectionCard(
                title = "IMMEDIATE CONTEXT",
                actionLabel = "Agenda View",
                onAction = { onNavigate(SanctuaryRoute.TIME_BLOCK) }
            ) {
                val active = cmd.nowBlock
                if (active != null) {
                    val activeCat = tbCats.firstOrNull { it.id == active.block.category }
                    CairnSunkenBox(borderColor = style.ember) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CairnTagBadge(text = "ACTIVE BLOCK", isEmber = true)
                            Text(
                                text = active.derived.timeRangeLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(activeCat?.icon ?: "⏳", fontSize = 18.sp)
                            Text(
                                text = active.block.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnPrimaryButton(
                                onClick = { viewModel.toggleCompleteTimeBlock(active.block.id) },
                                containerColor = style.ember,
                                contentColor = style.onEmber,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(CairnIcons.CheckCircle2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Finish Block", style = MaterialTheme.typography.labelMedium)
                            }
                            CairnSecondaryButton(
                                onClick = { viewModel.openFocusSession(active.block.id) }
                            ) {
                                Icon(CairnIcons.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Focus", style = MaterialTheme.typography.labelMedium)
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    frictionTarget = Triple(
                                        active.block.id,
                                        active.block.title,
                                        active.derived.timeRangeLabel
                                    )
                                }
                            ) {
                                Text("Friction", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                val next = cmd.nextBlock
                if (next != null && next.block.id != active?.block?.id) {
                    val nextCat = tbCats.firstOrNull { it.id == next.block.category }
                    CairnSunkenBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "UP NEXT · ${next.derived.timeRangeLabel}",
                                    style = CairnSectionKicker.copy(fontFamily = CairnMonoFamily),
                                    color = style.text2
                                )
                                Text(
                                    text = "${nextCat?.icon ?: "⏳"} ${next.block.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = style.text
                                )
                            }
                            CairnSecondaryButton(
                                onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Open Plan", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                if (cmd.recoveryBlocks.isNotEmpty()) {
                    val visibleRecovery = if (showAllRecovery) cmd.recoveryBlocks else cmd.recoveryBlocks.take(2)
                    CairnSunkenBox(borderColor = style.warn.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RECOVERY NEEDED (${cmd.recoveryBlocks.size})",
                                style = CairnSectionKicker,
                                color = style.warn
                            )
                            Text(
                                text = "Reschedule without guilt",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        visibleRecovery.forEach { recEntry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${recEntry.derived.timeRangeLabel} · ${recEntry.block.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.rescheduleTimeBlock(
                                                recEntry.block.id,
                                                RescheduleTarget.NextFree(
                                                    dateStr = today,
                                                    nowMinutes = nowMinutes,
                                                    todayStr = today
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Next Slot", style = MaterialTheme.typography.labelSmall)
                                    }
                                    CairnSecondaryButton(
                                        onClick = { viewModel.toggleCompleteTimeBlock(recEntry.block.id) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Done", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        if (cmd.recoveryBlocks.size > 2) {
                            CairnSecondaryButton(
                                onClick = { showAllRecovery = !showAllRecovery },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (showAllRecovery) "Show Fewer Recovery Items" else "See All ${cmd.recoveryBlocks.size} Recovery Items",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                if (cmd.plannedBlocks.isNotEmpty()) {
                    val plannedCap = if (cmd.lowEnergyMode) 2 else 3
                    Text(
                        text = "PLANNED TODAY (${cmd.plannedBlocks.size})",
                        style = CairnSectionKicker,
                        color = style.text2
                    )
                    cmd.plannedBlocks.take(plannedCap).forEach { entry ->
                        PlannedTodayRow(
                            entry = entry,
                            categoryIcon = tbCats.firstOrNull { it.id == entry.block.category }?.icon ?: "⏳",
                            onToggle = { viewModel.toggleCompleteTimeBlock(entry.block.id) },
                            onLogFriction = {
                                frictionTarget = Triple(
                                    entry.block.id,
                                    entry.block.title,
                                    entry.derived.timeRangeLabel
                                )
                            }
                        )
                    }
                    if (cmd.plannedBlocks.size > plannedCap) {
                        CairnSecondaryButton(
                            onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("See all ${cmd.plannedBlocks.size} planned blocks", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (cmd.unscheduledBlocks.isNotEmpty()) {
                    val unschedCap = if (cmd.lowEnergyMode) 2 else 4
                    Text(
                        text = "UNSCHEDULED BACKLOG (${cmd.unscheduledBlocks.size})",
                        style = CairnSectionKicker,
                        color = style.text2
                    )
                    cmd.unscheduledBlocks.take(unschedCap).forEach { item ->
                        UnscheduledAgendaRow(
                            item = item,
                            onScheduleNextFree = {
                                viewModel.rescheduleTimeBlock(
                                    item.block.id,
                                    RescheduleTarget.NextFree(
                                        dateStr = today,
                                        nowMinutes = nowMinutes,
                                        todayStr = today
                                    )
                                )
                            },
                            onToggleComplete = { viewModel.toggleCompleteTimeBlock(item.block.id) }
                        )
                    }
                }

                if (active == null && cmd.nextBlock == null && cmd.plannedBlocks.isEmpty() && cmd.recoveryBlocks.isEmpty()) {
                    CairnSunkenBox {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                if (cmd.completedBlocks.isNotEmpty()) CairnIcons.CheckCircle2 else CairnIcons.Calendar,
                                contentDescription = null,
                                tint = if (cmd.completedBlocks.isNotEmpty()) style.ok else style.text2,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (cmd.completedBlocks.isNotEmpty()) {
                                    "All scheduled blocks completed for today."
                                } else {
                                    "No scheduled time blocks yet for today."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CairnSecondaryButton(
                                onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Plan Schedule", style = MaterialTheme.typography.labelMedium)
                            }
                            CairnSecondaryButton(
                                onClick = { showQuickAddModal = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Quick Capture", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                if (cmd.completedBlocks.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable { showCompletedBlocks = !showCompletedBlocks }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Completed today (${cmd.completedBlocks.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.text2
                            )
                            Icon(
                                if (showCompletedBlocks) CairnIcons.ChevronUp else CairnIcons.ChevronDown,
                                contentDescription = null,
                                tint = style.text2,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    AnimatedVisibility(visible = showCompletedBlocks) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            cmd.completedBlocks.forEach { item ->
                                CompletedAgendaRow(item)
                            }
                        }
                    }
                }

                if (cmd.dueRecallCount > 0 || nextReminder != null) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (cmd.dueRecallCount > 0) {
                            CairnSunkenBox(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .clickable { onNavigateGrowth(GrowthHub.RECALL) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(CairnIcons.Brain, contentDescription = null, tint = style.emberText, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "${cmd.dueRecallCount} Recall Due",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                }
                                Text(
                                    text = "Start quick review",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.emberText
                                )
                            }
                        }
                        if (nextReminder != null) {
                            CairnSunkenBox(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .clickable { onNavigate(SanctuaryRoute.REMINDERS) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(CairnIcons.Bell, contentDescription = null, tint = style.text2, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = nextReminder.second,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                }
                                Text(
                                    text = nextReminder.first,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Quick Access Grid (2x3 flat Ink & Ember cards)
        item(key = "quick-access") {
            SanctuarySectionCard(
                title = "QUICK ACCESS",
                actionLabel = "Quick Add",
                onAction = { showQuickAddModal = true }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAccessTile(
                        title = "Systems",
                        subtitle = "${cmd.activeSystemsCount} active",
                        icon = CairnIcons.SlidersHorizontal,
                        onClick = { onNavigateGrowth(GrowthHub.SYSTEMS) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Time Block",
                        subtitle = "${cmd.plannedBlocks.size + (if (cmd.nowBlock != null) 1 else 0)} today",
                        icon = CairnIcons.Clock,
                        onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Recall",
                        subtitle = if (cmd.dueRecallCount > 0) "${cmd.dueRecallCount} due" else "Up to date",
                        icon = CairnIcons.Brain,
                        onClick = { onNavigateGrowth(GrowthHub.RECALL) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAccessTile(
                        title = "Mind Map",
                        subtitle = "Goal tree",
                        icon = CairnIcons.Compass,
                        onClick = { onNavigateGrowth(GrowthHub.MINDMAP) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Reflect",
                        subtitle = if (latestJournalOverall != null) "Mood ${latestJournalOverall.m + 1}/5" else "Check-in",
                        icon = CairnIcons.BookOpen,
                        onClick = { onNavigate(SanctuaryRoute.REFLECT) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Alerts",
                        subtitle = nextReminder?.second ?: "Cues",
                        icon = CairnIcons.Bell,
                        onClick = { onNavigate(SanctuaryRoute.REMINDERS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6. Offline Plugins & Visual Builder Card (matches Preview)
        item(key = "plugins-launcher") {
            SanctuarySectionCard(
                title = "PLUGINS & BUILDER (${enabledPlugins.size})",
                actionLabel = "Manage Plugins",
                onAction = { onNavigate(SanctuaryRoute.PLUGINS) }
            ) {
                if (enabledPlugins.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnSecondaryButton(
                            onClick = { onNavigate(SanctuaryRoute.PLUGINS) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Load .bloomplugin", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = { onNavigate(SanctuaryRoute.PLUGIN_EDITOR) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Visual Builder", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        enabledPlugins.take(3).forEach { plugin ->
                            CairnSunkenBox(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .clickable {
                                        viewModel.openPluginRunner(plugin.pluginId)
                                        onNavigate(SanctuaryRoute.PLUGIN_DETAIL)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = plugin.displayName.ifBlank { plugin.pluginId },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = style.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "v${plugin.activeVersion} · Open dedicated runner slot",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                            color = style.text2
                                        )
                                    }
                                    Icon(
                                        CairnIcons.ChevronRight,
                                        contentDescription = "Open ${plugin.displayName}",
                                        tint = style.emberText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. More for Today (Collapsible Secondary Deck including Future Horizons)
        item(key = "more-for-today") {
            val horizons = appState.futureHorizonPlans.orEmpty().sortedBy { it.startDate }
            SanctuarySectionCard(
                title = "MORE FOR TODAY",
                actionLabel = if (showMoreForToday) "Hide" else "Open",
                onAction = { showMoreForToday = !showMoreForToday }
            ) {
                val moodText = latestJournalOverall?.let { "${it.m + 1}/5" } ?: "—"
                Text(
                    text = "Practices $habitsDoneCount/${habits.size} · Horizons ${horizons.size} · Mood $moodText",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                AnimatedVisibility(visible = showMoreForToday) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(thickness = 1.dp, color = style.line)

                        // Future Horizon Plans
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "FUTURE HORIZONS (${horizons.size})",
                                    style = CairnSectionKicker,
                                    color = style.text2
                                )
                                CairnSecondaryButton(
                                    onClick = {
                                        editingHorizonPlan = null
                                        showHorizonModal = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Plan Horizon", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (horizons.isEmpty()) {
                                CairnSunkenBox {
                                    Text(
                                        text = "Plan trips, study milestones, or walks with advance reminders.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                }
                            } else {
                                horizons.take(4).forEach { plan ->
                                    CairnSunkenBox {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "🗓️ ${plan.title}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = style.text,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        append(plan.startDate)
                                                        if (plan.isRange && !plan.endDate.isNullOrBlank()) append(" → ${plan.endDate}")
                                                        if (!plan.startTime.isNullOrBlank()) append(" @ ${plan.startTime}")
                                                        if (!plan.location.isNullOrBlank()) append(" · ${plan.location}")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                                    color = style.text2,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(style.smallCorner))
                                                        .clickable {
                                                            editingHorizonPlan = plan
                                                            showHorizonModal = true
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(CairnIcons.Edit3, contentDescription = "Edit ${plan.title}", tint = style.text2, modifier = Modifier.size(16.dp))
                                                }
                                                if (confirmDeleteHorizonId == plan.id) {
                                                    CairnSecondaryButton(
                                                        onClick = {
                                                            viewModel.deleteFutureHorizonPlan(plan.id)
                                                            confirmDeleteHorizonId = null
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Text("Confirm", style = MaterialTheme.typography.labelSmall, color = style.danger)
                                                    }
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(RoundedCornerShape(style.smallCorner))
                                                            .clickable { confirmDeleteHorizonId = plan.id },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(CairnIcons.Trash2, contentDescription = "Delete ${plan.title}", tint = style.text2, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = style.line)

                        // Mode Toggle
                        CairnSunkenBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Minimum Viable Day (MVD)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = style.text
                                    )
                                    Text(
                                        text = "Filter checklist down to essential anchor practices",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2
                                    )
                                }
                                CairnSwitch(
                                    checked = appState.mvdModeEnabled == true,
                                    onCheckedChange = { viewModel.toggleMvdMode() },
                                    contentDescriptionLabel = "Toggle Minimum Viable Day"
                                )
                            }
                        }

                        // Mood Quick Check-in
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "QUICK MOOD CHECK-IN",
                                style = CairnSectionKicker,
                                color = style.text2
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0 to "1", 1 to "2", 2 to "3", 3 to "4", 4 to "5").forEach { (score, label) ->
                                    CairnSelectChip(
                                        label = label,
                                        selected = latestJournalToday?.m == score,
                                        onClick = {
                                            viewModel.saveJournalEntry(
                                                text = "Quick mood check-in ($label/5)",
                                                mood = score,
                                                tags = listOf("checkin")
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Habits Checklist
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TODAY'S PRACTICES ($habitsDoneCount/${habits.size})",
                                style = CairnSectionKicker,
                                color = style.text2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CairnSecondaryButton(
                                    onClick = { showCompletedHabits = !showCompletedHabits },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(if (showCompletedHabits) "Hide Done" else "Show Done", style = MaterialTheme.typography.labelSmall)
                                }
                                CairnSecondaryButton(
                                    onClick = { showQuickAddModal = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        val displayedHabits = if (showCompletedHabits) {
                            habits
                        } else {
                            habits.filter { (habitCountsToday[it.id] ?: 0) < it.g }
                        }
                        if (displayedHabits.isEmpty()) {
                            CairnSunkenBox {
                                Text(
                                    text = if (habits.isEmpty()) "No practices added yet." else "All visible practices checked for today.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                displayedHabits.forEach { habit ->
                                    HabitChecklistRow(
                                        habit = habit,
                                        currentCount = habitCountsToday[habit.id] ?: 0,
                                        onToggle = { viewModel.toggleHabit(habit.id) },
                                        onIncrement = { delta ->
                                            viewModel.logHabitDelta(
                                                habitId = habit.id,
                                                countDelta = delta,
                                                xpDelta = if (delta > 0) 5 else 0
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // Growth Pillars Snapshot
                        if (cmd.activePillars.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "GROWTH SNAPSHOT",
                                        style = CairnSectionKicker,
                                        color = style.text2
                                    )
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable { onNavigate(SanctuaryRoute.GROWTH) }
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "See All >",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = style.emberText
                                        )
                                    }
                                }
                                cmd.activePillars.take(3).forEach { pillar ->
                                    val children = appState.nodes.filter { it.p == pillar.id && it.isArchived != true }
                                    val directDone = appState.ev.any { it.n == pillar.id && it.d == today }
                                    val pct = when {
                                        children.isNotEmpty() -> {
                                            val doneChildren = children.count { c -> (habitCountsToday[c.id] ?: 0) >= c.g }
                                            (doneChildren * 100) / children.size
                                        }
                                        directDone -> 100
                                        else -> 0
                                    }
                                    PillarSnapshotRow(
                                        pillar = pillar,
                                        progressPercent = pct,
                                        onClick = { viewModel.togglePillar(pillar.id) }
                                    )
                                }
                            }
                        }

                        // Guided Routine Rituals & Breath Pacer
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "GUIDED RITUALS",
                                style = CairnSectionKicker,
                                color = style.text2
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CairnSecondaryButton(
                                    onClick = { showBreathModal = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(CairnIcons.Wind, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Breath Pacer", style = MaterialTheme.typography.labelMedium)
                                }
                                CairnPrimaryButton(
                                    onClick = { activeRoutine = primaryRoutine },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Routine Flow (+30 XP)", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickAddModal) {
        TodayQuickAddDialog(
            appState = appState,
            today = today,
            onDismiss = { showQuickAddModal = false },
            onSaveHabit = { name, emoji, anchor, cue, essential ->
                val now = System.currentTimeMillis()
                val newId = "n_$now"
                val parentPillar = appState.nodes.firstOrNull { it.p == "0" && it.isArchived != true }?.id ?: "learn"
                viewModel.upsertNodeItem(
                    NodeItem(
                        id = newId,
                        p = parentPillar,
                        e = emoji,
                        n = name,
                        k = "check",
                        g = 1,
                        nature = "habit",
                        ifThenAnchor = anchor,
                        routineTime = "anytime",
                        note = cue
                    )
                )
                if (essential) {
                    val merged = (appState.mvdEssentialTaskIds.orEmpty() + newId).distinct()
                    viewModel.setMvdEssentialIds(merged)
                }
            },
            onSaveTask = { title, duration, todayDate ->
                viewModel.submitQuickAdd(
                    kind = "task",
                    title = title,
                    categoryOrPillar = "build",
                    durationMinutes = duration,
                    startTime = "",
                    dateStr = todayDate
                )
            },
            onSaveHorizon = { title, startDate, isRange, endDate, startTime, loc ->
                val now = System.currentTimeMillis()
                viewModel.addFutureHorizonPlan(
                    FutureHorizonPlan(
                        id = "hor_$now",
                        title = title,
                        startDate = startDate,
                        endDate = endDate,
                        startTime = startTime,
                        isRange = isRange,
                        location = loc,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        )
    }

    frictionTarget?.let { (id, title, scheduledTime) ->
        FrictionLogDialog(
            taskTitle = title,
            scheduledTime = scheduledTime,
            onDismiss = { frictionTarget = null },
            onSave = { reason, adjustment ->
                viewModel.logFrictionReason(
                    taskId = id,
                    taskTitle = title,
                    reason = reason,
                    note = adjustment.ifBlank { null }
                )
                frictionTarget = null
            }
        )
    }

    if (showHorizonModal) {
        HorizonPlanDialog(
            initialPlan = editingHorizonPlan,
            defaultDate = today,
            onDismiss = {
                showHorizonModal = false
                editingHorizonPlan = null
            },
            onSave = { title, startDate, isRange, endDate, startTime, loc, id ->
                val now = System.currentTimeMillis()
                val existing = editingHorizonPlan
                val plan = if (id != null && existing != null) {
                    existing.copy(
                        title = title,
                        startDate = startDate,
                        isRange = isRange,
                        endDate = endDate,
                        startTime = startTime,
                        location = loc,
                        updatedAt = now
                    )
                } else {
                    FutureHorizonPlan(
                        id = "hor_$now",
                        title = title,
                        startDate = startDate,
                        isRange = isRange,
                        endDate = endDate,
                        startTime = startTime,
                        location = loc,
                        createdAt = now,
                        updatedAt = now
                    )
                }
                viewModel.addFutureHorizonPlan(plan)
                showHorizonModal = false
                editingHorizonPlan = null
            }
        )
    }

    if (showBreathModal) {
        BreathPacerDialog(
            reducedMotion = style.reducedMotion,
            onDismiss = { showBreathModal = false }
        )
    }

    activeRoutine?.let { routine ->
        RoutinePlayerDialog(
            routine = routine,
            onDismiss = { activeRoutine = null },
            onComplete = {
                viewModel.completeRoutine(routine)
                activeRoutine = null
            }
        )
    }

    if (showOemGuide) {
        OemBatteryGuideDialog(
            scheduler = viewModel.scheduler,
            onDismiss = { showOemGuide = false }
        )
    }
}

@Composable
private fun QuickAccessTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        modifier = modifier
            .heightIn(min = 74.dp)
            .clip(RoundedCornerShape(style.controlCorner))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surfaceSunken,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = style.text2,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = style.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlannedTodayRow(
    entry: TimelineAgendaEntry,
    categoryIcon: String,
    onToggle: () -> Unit,
    onLogFriction: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox(
        borderColor = if (entry.gapBeforeMinutes == 0 && entry.gapStartTime != null) {
            style.warn.copy(alpha = 0.45f)
        } else {
            style.line
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.derived.timeRangeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.emberText
                )
                Text(
                    text = "$categoryIcon ${entry.block.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CairnSecondaryButton(
                    onClick = onLogFriction,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(CairnIcons.AlertTriangle, contentDescription = "Friction", modifier = Modifier.size(14.dp))
                }
                CairnSecondaryButton(
                    onClick = onToggle,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(CairnIcons.Check, contentDescription = "Done", modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun CompletedAgendaRow(item: UnscheduledAgendaItem) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.CheckCircle2, contentDescription = null, tint = style.ok, modifier = Modifier.size(16.dp))
                Text(
                    text = item.block.title,
                    style = MaterialTheme.typography.bodySmall,
                    textDecoration = TextDecoration.LineThrough,
                    color = style.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = item.derived.timeRangeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text2
            )
        }
    }
}

@Composable
private fun UnscheduledAgendaRow(
    item: UnscheduledAgendaItem,
    onScheduleNextFree: () -> Unit,
    onToggleComplete: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox {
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
                        .size(48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .background(if (item.block.completed) style.primary else style.surface)
                        .clickable { onToggleComplete() },
                    contentAlignment = Alignment.Center
                ) {
                    if (item.block.completed) {
                        Icon(
                            CairnIcons.Check,
                            contentDescription = "Completed",
                            tint = style.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(style.surfaceSunken)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.block.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (item.block.completed) style.text2 else style.text,
                        textDecoration = if (item.block.completed) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.derived.durationMinutes}m · Flexible",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text2
                    )
                }
            }
            CairnSecondaryButton(
                onClick = onScheduleNextFree,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(CairnIcons.Clock, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("Place", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun HabitChecklistRow(
    habit: NodeItem,
    currentCount: Int,
    onToggle: () -> Unit,
    onIncrement: (Int) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val checked = currentCount >= habit.g
    CairnSunkenBox(
        borderColor = if (checked) style.ok.copy(alpha = 0.4f) else style.line
    ) {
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
                Text(habit.e, fontSize = 18.sp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = habit.n,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (checked) style.text2 else style.text
                    )
                    if (!habit.ifThenAnchor.isNullOrBlank()) {
                        Text(
                            text = "Cue: ${habit.ifThenAnchor}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }
            if (habit.k == "count") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = { onIncrement(-1) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(CairnIcons.Minus, contentDescription = "Decrease", modifier = Modifier.size(14.dp))
                    }
                    Text(
                        text = "$currentCount/${habit.g}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                        color = style.text
                    )
                    CairnPrimaryButton(
                        onClick = { onIncrement(1) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(CairnIcons.Plus, contentDescription = "Increase", modifier = Modifier.size(14.dp))
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .background(if (checked) style.primary else style.surface)
                        .clickable { onToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    if (checked) {
                        Icon(
                            CairnIcons.Check,
                            contentDescription = "Checked",
                            tint = style.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(style.surfaceSunken)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PillarSnapshotRow(
    pillar: NodeItem,
    progressPercent: Int,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pct = progressPercent.coerceIn(0, 100)
    CairnSunkenBox(
        modifier = Modifier
            .clip(RoundedCornerShape(style.controlCorner))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${pillar.e} ${pillar.n}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = style.text
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text2
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(style.smallCorner))
                .background(style.surface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct / 100f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(style.smallCorner))
                    .background(style.ember)
            )
        }
    }
}

@Composable
fun SanctuarySectionCard(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = CairnSectionKicker,
                color = style.text2,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            if (actionLabel != null && onAction != null) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .clickable { onAction() }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = style.emberText,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        content()
    }
}
