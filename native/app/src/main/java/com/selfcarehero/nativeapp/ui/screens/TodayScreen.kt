package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.LifeAtlasEngine
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.RoutineFlow
import com.selfcarehero.nativeapp.domain.RoutineStep
import com.selfcarehero.nativeapp.domain.SanctuaryDepthEngine
import com.selfcarehero.nativeapp.domain.SelfCarePsychologyEngine
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.WholeLifeDomainEngine
import com.selfcarehero.nativeapp.domain.TimelineAgendaEntry
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.TodayScheduleStatus
import com.selfcarehero.nativeapp.domain.ToolkitTab
import com.selfcarehero.nativeapp.domain.UnscheduledAgendaItem
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.checkInRelationshipContact
import com.selfcarehero.nativeapp.ui.dismissPostUrgeBecomingPrompt
import com.selfcarehero.nativeapp.ui.finishPersistedTimer
import com.selfcarehero.nativeapp.ui.hideBecomingOnToday
import com.selfcarehero.nativeapp.ui.openCreateTimeBlockAtSlot
import com.selfcarehero.nativeapp.ui.openEveningShutdown
import com.selfcarehero.nativeapp.ui.openFieldbook
import com.selfcarehero.nativeapp.ui.openFocusSession
import com.selfcarehero.nativeapp.ui.openLifeConstellation
import com.selfcarehero.nativeapp.ui.openLifeToolkit
import com.selfcarehero.nativeapp.ui.openPocketWinsJar
import com.selfcarehero.nativeapp.ui.openPluginRunner
import com.selfcarehero.nativeapp.ui.openPluginWorkspaceV2
import com.selfcarehero.nativeapp.ui.openThoughtReframe
import com.selfcarehero.nativeapp.ui.openWarmConnectionSheet
import com.selfcarehero.nativeapp.ui.pausePersistedTimer
import com.selfcarehero.nativeapp.ui.pauseTimeBlock
import com.selfcarehero.nativeapp.ui.recordBecomingPracticeAction
import com.selfcarehero.nativeapp.ui.rescheduleTimeBlock
import com.selfcarehero.nativeapp.ui.resumePersistedTimer
import com.selfcarehero.nativeapp.ui.resumeTimeBlock
import com.selfcarehero.nativeapp.ui.setDailyWeather
import com.selfcarehero.nativeapp.ui.startFieldbookStepMode
import com.selfcarehero.nativeapp.ui.startTimeBlock
import com.selfcarehero.nativeapp.ui.swapTodayBecomingPractice
import com.selfcarehero.nativeapp.ui.toggleCompleteTimeBlock
import com.selfcarehero.nativeapp.ui.components.BoundFederatedPluginSearchSection
import com.selfcarehero.nativeapp.ui.components.BoundIsolatedHostSlotSection
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnEmptyState
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnListRow
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSegmentBar
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnStatusDot
import com.selfcarehero.nativeapp.ui.components.CairnStatusTone
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CairnTimelineBlockSurface
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.components.LivingCairnStackCard
import com.selfcarehero.nativeapp.ui.components.MorningSanctuaryHeroCard
import com.selfcarehero.nativeapp.ui.components.SdtNourishmentCard
import com.selfcarehero.nativeapp.ui.components.WarmthPulseTodayCard
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private enum class TodayHomeTab {
    NOW,
    AGENDA,
    PULSE,
    HUBS
}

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
    val alarmHealth by viewModel.alarmHealth.collectAsState()
    val pluginRegistry by viewModel.pluginRegistry.collectAsState()
    val pluginV2Registry by viewModel.pluginV2Registry.collectAsState()
    val todaySlotContributions by viewModel.todaySlotContributions.collectAsState()
    val quickActionSlotContributions by viewModel.quickActionSlotContributions.collectAsState()
    val searchProviderCount by viewModel.searchProviderCount.collectAsState()

    var today by remember { mutableStateOf(DateTimeUtils.todayStr()) }
    val persistedWeatherId = remember(appState.userSettings, today) {
        SanctuaryDepthEngine.readPersistedWeather(appState, today).id
    }
    val dateFmt = remember(today) {
        runCatching {
            DateTimeUtils.parseDateISO(today).format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
        }.getOrDefault(today)
    }

    var nowMinutes by remember {
        mutableIntStateOf(LocalTime.now().hour * 60 + LocalTime.now().minute)
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            val freshToday = DateTimeUtils.todayStr()
            if (freshToday != today) {
                today = freshToday
            }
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
    val dailyPace = remember(appState, today) {
        GamificationAndRewardEngine.computeDailyPaceStatus(appState, today)
    }
    val comebackOffer = appState.comebackBonus?.takeIf { it.pending }

    var activeHomeTabName by rememberSaveable { mutableStateOf(TodayHomeTab.NOW.name) }
    val activeHomeTab = TodayHomeTab.entries.firstOrNull { it.name == activeHomeTabName } ?: TodayHomeTab.NOW
    var showMoreForToday by rememberSaveable { mutableStateOf(true) }
    var showAllRecovery by rememberSaveable { mutableStateOf(false) }
    var showCompletedBlocks by rememberSaveable { mutableStateOf(false) }
    var showCompletedHabits by rememberSaveable { mutableStateOf(true) }
    var expandedAgendaBlockId by rememberSaveable { mutableStateOf<String?>(null) }

    var showQuickAddModal by rememberSaveable { mutableStateOf(false) }
    var frictionTarget by remember { mutableStateOf<Triple<String, String, String?>?>(null) }
    var showHorizonModal by rememberSaveable { mutableStateOf(false) }
    var editingHorizonPlan by remember { mutableStateOf<FutureHorizonPlan?>(null) }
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

    val openAgendaCount = cmd.quickStats.openBlocks

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
    ) {
        // Sticky compact editorial workspace header + sub-tab switcher
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(style.bg)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "$greeting · $dateFmt",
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
                            text = "${appState.dailyThreeStreak.cur}d streak · Lv.${progression.level} · $openAgendaCount open",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text3,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val aiPal = style.categoryPalette("learning")
                        val focusPal = style.categoryPalette("deep-work")
                        Surface(
                            color = aiPal.soft,
                            border = BorderStroke(1.dp, aiPal.border),
                            shape = RoundedCornerShape(style.controlCorner),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Button) { onNavigate(SanctuaryRoute.AI_HUB) }
                                .semantics { contentDescription = "Open AI Hub & Harness" }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = CairnIcons.Bot,
                                    contentDescription = null,
                                    tint = aiPal.main,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            color = focusPal.soft,
                            border = BorderStroke(1.dp, focusPal.border),
                            shape = RoundedCornerShape(style.controlCorner),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Button) { viewModel.openFocusSession(null) }
                                .semantics { contentDescription = "Start Focus Session" }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = CairnIcons.Timer,
                                    contentDescription = null,
                                    tint = focusPal.main,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            color = style.primary,
                            shape = RoundedCornerShape(style.controlCorner),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Button) { showQuickAddModal = true }
                                .semantics { contentDescription = "Quick Add Item" }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = CairnIcons.Plus,
                                    contentDescription = null,
                                    tint = style.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                CairnSegmentBar(
                    items = listOf(
                        TodayHomeTab.NOW to "Now",
                        TodayHomeTab.AGENDA to if (openAgendaCount > 0) "Agenda ($openAgendaCount)" else "Agenda",
                        TodayHomeTab.PULSE to "Pulse",
                        TodayHomeTab.HUBS to "Hubs"
                    ),
                    selectedValue = activeHomeTab,
                    onSelect = { activeHomeTabName = it.name }
                )
            }
            CairnEditorialDivider()
        }

    LazyColumn(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(style.bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // 1. Contextual Banners (Ink & Ember flat cards) — always shown on NOW
        if (activeHomeTab == TodayHomeTab.NOW) {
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

        // 1b. Illustrated Morning Sanctuary Hero & Emotional Weather Check-In
        item(key = "morning-sanctuary-hero") {
            MorningSanctuaryHeroCard(
                weatherId = persistedWeatherId,
                greeting = greeting,
                dateFmt = dateFmt,
                levelText = "Lv.${progression.level} ${progression.rankTitle}",
                onSelectWeather = { viewModel.setDailyWeather(it) },
                onOpenToolkitTab = { tab -> viewModel.openLifeToolkit(tab) },
                onOpenPocketWins = { viewModel.openPocketWinsJar() },
                onEnableLowEnergy = {
                    if (!cmd.lowEnergyMode) viewModel.toggleLowEnergy()
                },
                lowEnergyActive = cmd.lowEnergyMode
            )
        }
        }

        // 1c. Interactive Living Cairn Stone Stack & Day-Season Rituals
        if (activeHomeTab == TodayHomeTab.PULSE) {
        item(key = "living-cairn-stack") {
            val season = remember(nowMinutes) {
                SanctuaryDepthEngine.resolveDaySeason(nowMinutes / 60)
            }
            LivingCairnStackCard(
                appState = appState,
                todayIso = today,
                daySeason = season,
                onOpenThoughtReframe = { viewModel.openThoughtReframe() },
                onOpenEveningShutdown = { viewModel.openEveningShutdown() },
                onOpenPocketWins = { viewModel.openPocketWinsJar() },
                onOpenStoneSource = { sourceKind, entityId ->
                    when (sourceKind) {
                        "habit" -> onNavigateGrowth(GrowthHub.SYSTEMS)
                        "timeblock" -> onNavigate(SanctuaryRoute.TIME_BLOCK)
                        "kindness" -> viewModel.openPocketWinsJar()
                        "reflect" -> onNavigate(SanctuaryRoute.REFLECT)
                        "relationship" -> {
                            if (entityId.isNotBlank()) viewModel.openWarmConnectionSheet(entityId)
                            else viewModel.openLifeConstellation()
                        }
                        else -> viewModel.openLifeConstellation()
                    }
                }
            )
        }
        }

        // 2. Greeting & Focus Command Card
        if (activeHomeTab == TodayHomeTab.NOW) {
        item(key = "command-center") {
            val joyPal = style.categoryPalette("joy")
            val focusPal = style.categoryPalette("deep-work")
            val feedCount = appState.ecosystemFeed?.size ?: 0
            CairnCard(borderColor = focusPal.border) {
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
                        CategoryIconTile(
                            category = "deep-work",
                            size = CategoryTileSize.MD
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            CairnTagBadge(
                                text = "Today's Focus",
                                tint = focusPal.ink,
                                background = focusPal.soft,
                                border = focusPal.border
                            )
                            Text(
                                text = cmd.stateHeadline,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = style.displayFontFamily
                                ),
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
                    }
                    CairnStatPill(
                        label = "Streak",
                        value = "${appState.dailyThreeStreak.cur}d",
                        categoryKey = "joy",
                        icon = CairnIcons.Flame
                    )
                }

                // At-a-glance status & single timeline preview (answers Now / Next / Progress)
                val nowPreviewEntry = remember(cmd.nowBlock, cmd.dayTimeline) {
                    cmd.nowBlock ?: cmd.dayTimeline.timelinePeriods
                        .asSequence()
                        .flatMap { it.entries.asSequence() }
                        .firstOrNull()
                }
                val totalTodayBlocks = (cmd.dayTimeline.counts.totalActionable + cmd.completedBlocks.size).coerceAtLeast(0)
                val dayProgressFrac = if (totalTodayBlocks > 0) {
                    (cmd.completedBlocks.size.toFloat() / totalTodayBlocks.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val statusTone = when {
                    cmd.nowBlock != null -> CairnStatusTone.ACTIVE
                    cmd.scheduleStatus == TodayScheduleStatus.EMPTY -> CairnStatusTone.NEUTRAL
                    openAgendaCount == 0 && cmd.completedBlocks.isNotEmpty() -> CairnStatusTone.COMPLETED
                    else -> CairnStatusTone.PLANNED
                }
                val statusLabel = when (statusTone) {
                    CairnStatusTone.ACTIVE -> "In progress"
                    CairnStatusTone.COMPLETED -> "Day complete"
                    CairnStatusTone.NEUTRAL -> "Open day"
                    else -> "$openAgendaCount planned"
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnStatusDot(label = statusLabel, tone = statusTone)
                        Text(
                            text = if (totalTodayBlocks > 0) {
                                "${cmd.completedBlocks.size}/$totalTodayBlocks blocks done"
                            } else {
                                "Flexible · ${cmd.unscheduledBlocks.size} queued"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2
                        )
                    }
                    if (totalTodayBlocks > 0) {
                        CairnProgressTrack(
                            progress = dayProgressFrac,
                            categoryKey = if (statusTone == CairnStatusTone.COMPLETED) "health" else "deep-work",
                            height = 5.dp,
                            contentDescriptionText = "${cmd.completedBlocks.size} of $totalTodayBlocks blocks completed"
                        )
                    }
                    if (nowPreviewEntry != null) {
                        val isPreviewActive = nowPreviewEntry.block.id == cmd.nowBlock?.block?.id
                        CairnTimelineBlockSurface(
                            categoryKey = nowPreviewEntry.block.category,
                            isActiveNow = isPreviewActive,
                            onClick = { activeHomeTabName = TodayHomeTab.AGENDA.name }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = if (isPreviewActive) "Now · ${nowPreviewEntry.block.title}" else "Next · ${nowPreviewEntry.block.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${nowPreviewEntry.derived.timeRangeLabel} · ${nowPreviewEntry.derived.durationMinutes}m",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                        color = style.text2
                                    )
                                }
                                Icon(
                                    imageVector = CairnIcons.ChevronRight,
                                    contentDescription = "View in Agenda",
                                    tint = style.text3,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Primary Agenda CTA + Ecosystem Feed
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(
                        onClick = { activeHomeTabName = TodayHomeTab.AGENDA.name },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            if (openAgendaCount > 0) "Open Agenda ($openAgendaCount)" else "Open Agenda",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.setEcosystemFeedOpen(true) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = CairnIcons.Activity,
                            contentDescription = "Ecosystem Feed",
                            tint = joyPal.main,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (feedCount > 0) "Feed ($feedCount)" else "Feed",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Subtle Coins & Daily XP Pace Strip
                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = joyPal.soft.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, joyPal.border),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "${appState.coins} coins · ${dailyPace.awardedXpToday}/${dailyPace.softCap} XP · ${dailyPace.tierLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = if (dailyPace.isCapReached) style.warn else joyPal.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val paceFrac = (dailyPace.awardedXpToday.toFloat() / dailyPace.hardCap.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val barTint = when {
                                dailyPace.isCapReached -> style.warn
                                dailyPace.awardedXpToday >= dailyPace.softCap -> style.ember
                                else -> style.ok
                            }
                            CairnProgressTrack(
                                progress = paceFrac,
                                height = 5.dp,
                                trackColor = style.surface,
                                indicatorColor = barTint,
                                contentDescriptionText = "${dailyPace.awardedXpToday} of ${dailyPace.softCap} daily XP earned"
                            )
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.setRewardStoreOpen(true) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.Coins,
                                contentDescription = "Open Reward Store",
                                tint = joyPal.main,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("Rewards", style = MaterialTheme.typography.labelSmall, color = style.text)
                        }
                    }
                }
            }
        }
        }

        // 2b. Interpersonal Warmth Pulse & Living Life Web Entry
        if (activeHomeTab == TodayHomeTab.PULSE) {
        item(key = "warmth-pulse-card") {
            WarmthPulseTodayCard(
                appState = appState,
                todayIso = today,
                onCheckInPerson = { personId ->
                    viewModel.checkInRelationshipContact(personId)
                },
                onDraftNote = { personId ->
                    viewModel.openWarmConnectionSheet(personId)
                },
                onOpenConstellation = { viewModel.openLifeConstellation() },
                onOpenPocketWins = { viewModel.openPocketWinsJar() },
                onOpenBoundaries = { viewModel.openLifeToolkit(ToolkitTab.BOUNDARIES) }
            )
        }

        // 2c. Self-Determination Theory 3-Need Nourishment Pulse
        item(key = "sdt-nourishment-pulse") {
            val sdtPulse = remember(appState.jr, appState.timeBlocks, appState.systems, appState.ev, appState.learnedItems, appState.goodDeeds, appState.impactDeeds, appState.relationshipContacts, today) {
                SanctuaryDepthEngine.computeSdtNourishmentPulse(appState, today)
            }
            SdtNourishmentCard(
                pulse = sdtPulse,
                onRefillNeed = { needId ->
                    when (needId) {
                        "autonomy" -> viewModel.openLifeToolkit(ToolkitTab.RESET)
                        "competence" -> onNavigate(SanctuaryRoute.TIME_BLOCK)
                        else -> {
                            val targetContact = SelfCarePsychologyEngine.computeLifeEcosystemGraph(appState, today).primaryDuePerson
                                ?: appState.relationshipContacts.firstOrNull()
                            if (targetContact != null) {
                                viewModel.openWarmConnectionSheet(targetContact.id)
                            } else {
                                viewModel.openLifeToolkit(ToolkitTab.BOUNDARIES)
                            }
                        }
                    }
                }
            )
        }
        }

        // 3. Today's Primary Life System Card
        if (activeHomeTab == TodayHomeTab.NOW) {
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

        // 3a. Calm shortcut strip to Learn & Money (full workspaces now live in Learn & You tabs)
        item(key = "today-learn-you-strip") {
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CairnSecondaryButton(
                        onClick = { onNavigate(SanctuaryRoute.LEARN) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open Learn")
                    }
                    CairnSecondaryButton(
                        onClick = { onNavigate(SanctuaryRoute.YOU) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Money & You")
                    }
                }
            }
        }

        // 3b. Optional Single Becoming Practice Today Card (max 1 item, hideable, snoozable, swappable, Low-Energy aware)
        item(key = "today-becoming-practice") {
            val becomingCandidate = remember(appState, today) {
                BecomingEngine.pickTodayPracticeCandidate(appState, today)
            }
            if (becomingCandidate != null) {
                val p = becomingCandidate.pathway
                val pr = becomingCandidate.practice
                val becomingPal = style.categoryPalette("relationships")
                var chosenSize by remember(p.id, pr.id, becomingCandidate.recommendedSize) {
                    mutableStateOf(becomingCandidate.recommendedSize)
                }
                var showBecomingHeaderMenu by remember(p.id, pr.id) { mutableStateOf(false) }
                var showBecomingMoreActions by remember(p.id, pr.id) { mutableStateOf(false) }
                val displayedAction = when (chosenSize) {
                    "minimum" -> pr.minimumAction.ifBlank { becomingCandidate.recommendedActionText }
                    "plan_b" -> pr.planBAction.ifBlank { pr.minimumAction.ifBlank { becomingCandidate.recommendedActionText } }
                    else -> pr.standardAction.ifBlank { becomingCandidate.recommendedActionText }
                }
                CairnCard(borderColor = becomingPal.border) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconTile(
                                category = "relationships",
                                size = CategoryTileSize.SM
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Becoming · ${p.domainName}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = style.displayFontFamily
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (becomingCandidate.isLowEnergyAdjusted) {
                                        CairnTagBadge(
                                            text = "Low-Energy -> Minimum",
                                            tint = becomingPal.ink,
                                            background = becomingPal.soft,
                                            border = becomingPal.border
                                        )
                                    }
                                    becomingCandidate.loggedTodayOutcome?.let { logged ->
                                        CairnTagBadge(
                                            text = when (logged) {
                                                "done" -> "Practised"
                                                "adapted" -> "Adapted"
                                                else -> "Not today"
                                            },
                                            isEmber = logged != "not_today"
                                        )
                                    }
                                }
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { showBecomingHeaderMenu = true },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = CairnIcons.MoreHorizontal,
                                    contentDescription = "Becoming practice options",
                                    tint = style.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showBecomingHeaderMenu,
                                onDismissRequest = { showBecomingHeaderMenu = false }
                            ) {
                                if (becomingCandidate.alternativeCount > 0) {
                                    DropdownMenuItem(
                                        text = { Text("Swap practice") },
                                        onClick = {
                                            showBecomingHeaderMenu = false
                                            viewModel.swapTodayBecomingPractice()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Snooze for today") },
                                    onClick = {
                                        showBecomingHeaderMenu = false
                                        viewModel.hideBecomingOnToday(hideCompletely = false)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Hide from Today") },
                                    onClick = {
                                        showBecomingHeaderMenu = false
                                        viewModel.hideBecomingOnToday(hideCompletely = true)
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = p.directionStatement,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (p.boundaryNote.isNotBlank()) {
                        Text(
                            text = "Boundary: ${p.boundaryNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = becomingPal.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Mode/Size selector right on Today card
                    val sizeOptions = buildList {
                        add("standard" to "Standard")
                        add("minimum" to "Minimum")
                        if (pr.planBAction.isNotBlank()) add("plan_b" to "Plan B")
                    }
                    CairnSegmentBar(
                        items = sizeOptions,
                        selectedValue = chosenSize,
                        onSelect = { chosenSize = it }
                    )

                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = becomingPal.soft.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, becomingPal.border),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = pr.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = displayedAction,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                            if (pr.cueText.isNotBlank()) {
                                Text(
                                    text = "Cue: ${pr.cueText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = becomingPal.ink
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.recordBecomingPracticeAction(
                                    pathwayId = p.id,
                                    practiceId = pr.id,
                                    actionType = if (chosenSize == "standard") "done" else "adapted",
                                    sizeUsed = chosenSize
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Practised", style = MaterialTheme.typography.labelMedium) }
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.recordBecomingPracticeAction(
                                    pathwayId = p.id,
                                    practiceId = pr.id,
                                    actionType = "adapted",
                                    sizeUsed = "minimum"
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(
                                "Tried a smaller version",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showBecomingMoreActions = true },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = CairnIcons.MoreHorizontal,
                                    contentDescription = "More Becoming actions",
                                    tint = style.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showBecomingMoreActions,
                                onDismissRequest = { showBecomingMoreActions = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Adjusted it") },
                                    onClick = {
                                        showBecomingMoreActions = false
                                        viewModel.recordBecomingPracticeAction(
                                            pathwayId = p.id,
                                            practiceId = pr.id,
                                            actionType = "adjusted",
                                            sizeUsed = if (pr.planBAction.isNotBlank()) "plan_b" else "adjusted"
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Not today") },
                                    onClick = {
                                        showBecomingMoreActions = false
                                        viewModel.recordBecomingPracticeAction(
                                            pathwayId = p.id,
                                            practiceId = pr.id,
                                            actionType = "not_today"
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Open in Studio") },
                                    onClick = {
                                        showBecomingMoreActions = false
                                        viewModel.openBecomingPathway(p.id)
                                        onNavigateGrowth(GrowthHub.STUDIO)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Reflect in Journal") },
                                    onClick = {
                                        showBecomingMoreActions = false
                                        viewModel.openJournalWithLink(
                                            JournalEntityLink("becoming", p.id, "Becoming: ${p.domainName}"),
                                            JournalEntryType.DAILY_REFLECTION.id
                                        )
                                        onNavigate(SanctuaryRoute.REFLECT)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3c. Optional calm Post-Urge Follow-Up Card (suppressed on distress phrases & dismissible)
        item(key = "today-becoming-post-urge") {
            val postUrge = remember(appState, today) {
                BecomingEngine.pickPostUrgeFollowUpCandidate(appState, today)
            }
            if (postUrge != null) {
                CairnSunkenBox(borderColor = style.line) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            CairnSectionTitle(
                                title = "Gentle Follow-Up After Urge Wave",
                                categoryKey = "rest",
                                icon = CairnIcons.Heart
                            )
                            Text(
                                text = "After '${postUrge.triggerText}' (${postUrge.dateStr}), would a calm 2-minute step or private note feel helpful?",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.dismissPostUrgeBecomingPrompt() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Not now", style = MaterialTheme.typography.labelSmall) }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        postUrge.suggestedPathway?.let { pw ->
                            val firstPr = pw.practices.firstOrNull { !it.isArchived }
                            if (firstPr != null) {
                                CairnPrimaryButton(
                                    onClick = {
                                        viewModel.recordBecomingPracticeAction(
                                            pathwayId = pw.id,
                                            practiceId = firstPr.id,
                                            actionType = "adapted",
                                            sizeUsed = "minimum",
                                            entryKind = "urge_followup",
                                            note = "Calm grounding after ${postUrge.triggerText}"
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("2-Min Grounding (${pw.domainName})", style = MaterialTheme.typography.labelSmall) }
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    viewModel.openBecomingPathway(pw.id)
                                    onNavigateGrowth(GrowthHub.STUDIO)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Open Studio", style = MaterialTheme.typography.labelSmall) }
                        }
                        CairnSecondaryButton(
                            onClick = {
                                postUrge.suggestedPathway?.let { pw ->
                                    viewModel.openJournalWithLink(
                                        JournalEntityLink("becoming", pw.id, "Becoming: ${pw.domainName}"),
                                        JournalEntryType.DAILY_REFLECTION.id
                                    )
                                }
                                onNavigate(SanctuaryRoute.REFLECT)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Reflect Privately", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
        }

        // 4. Option D: Unified Agenda (Next Best Step, In-Progress, and Morning/Afternoon/Evening Agenda)
        if (activeHomeTab == TodayHomeTab.AGENDA) {
        item(key = "unified-agenda") {
            SanctuarySectionCard(
                title = "Unified Agenda",
                categoryKey = "deep-work",
                icon = CairnIcons.CalendarCheck,
                actionLabel = "Plan Horizon",
                onAction = { onNavigate(SanctuaryRoute.TIME_BLOCK) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${cmd.dayTimeline.counts.totalActionable} scheduled · ${cmd.unscheduledBlocks.size} flexible · ${cmd.completedBlocks.size} done",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    CairnSecondaryButton(
                        onClick = { showQuickAddModal = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Quick Add", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // A. Context-Aware "Next Best Step" Recommendation Card
                val rec = cmd.nextBestStep
                CairnSunkenBox(
                    borderColor = if (rec.isEmberHighlight) style.ember.copy(alpha = 0.5f) else style.lineStrong
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CairnTagBadge(text = rec.badge, isEmber = rec.isEmberHighlight)
                                Text(
                                    text = "Next Best Step",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (rec.isEmberHighlight) style.emberText else style.text2
                                )
                                if (cmd.lowEnergyMode) {
                                    CairnTagBadge(text = "Low-Energy", isEmber = false)
                                }
                            }
                            Text(
                                text = rec.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = rec.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                            if (rec.reason.isNotBlank()) {
                                Text(
                                    text = rec.reason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (rec.actionType) {
                                "focus" -> {
                                    CairnPrimaryButton(
                                        onClick = { viewModel.openFocusSession(rec.targetBlock?.id) },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Focus", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                "resume" -> rec.targetBlock?.let { tb ->
                                    CairnPrimaryButton(
                                        onClick = {
                                            if (activeTimerSession != null) viewModel.resumePersistedTimer()
                                            viewModel.resumeTimeBlock(tb.id)
                                        },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Resume", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                "start" -> rec.targetBlock?.let { tb ->
                                    CairnPrimaryButton(
                                        onClick = { viewModel.startTimeBlock(tb.id) },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Start", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                "recover15m" -> rec.targetBlock?.let { tb ->
                                    CairnPrimaryButton(
                                        onClick = {
                                            viewModel.rescheduleTimeBlock(
                                                tb.id,
                                                RescheduleTarget.Recover15m(
                                                    startTime = TimeBlockLifecycleEngine.formatMinutesToHHMM(nowMinutes),
                                                    todayStr = today,
                                                    nowMinutes = nowMinutes
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("15m Catch-Up", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                "next_slot" -> rec.targetBlock?.let { tb ->
                                    CairnPrimaryButton(
                                        onClick = {
                                            viewModel.rescheduleTimeBlock(
                                                tb.id,
                                                RescheduleTarget.NextFree(
                                                    dateStr = today,
                                                    nowMinutes = nowMinutes,
                                                    todayStr = today
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Place in Slot", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                "plan" -> {
                                    CairnPrimaryButton(
                                        onClick = { showQuickAddModal = true },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Plan Stone", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                else -> {
                                    CairnSecondaryButton(
                                        onClick = { onNavigate(SanctuaryRoute.REFLECT) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Reflect", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            if (rec.targetBlock != null && rec.actionType != "focus" && rec.actionType != "resume") {
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.rescheduleTimeBlock(
                                            rec.targetBlock.id,
                                            RescheduleTarget.NextFree(
                                                dateStr = today,
                                                nowMinutes = nowMinutes,
                                                todayStr = today
                                            )
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Move slot", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // B. Single Unified In-Progress Item (Active Timer / Happening Now)
                val active = cmd.nowBlock
                val runningTimer = activeTimerSession
                if (active != null || runningTimer != null) {
                    val activeTitle = active?.block?.title ?: runningTimer?.title ?: "Focus Session"
                    val activeRange = active?.derived?.timeRangeLabel ?: (activeTimerSnap?.phaseLabel ?: "Timer Active")
                    val activeDuration = active?.derived?.durationMinutes ?: ((runningTimer?.targetWorkSeconds ?: 1800) / 60)
                    val activeId = active?.block?.id ?: runningTimer?.linkedBlockId

                    CairnTimelineBlockSurface(
                        categoryKey = active?.block?.category ?: "deep-work",
                        isActiveNow = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CairnStatusDot(
                                    label = "In Progress",
                                    tone = CairnStatusTone.ACTIVE
                                )
                                Text("·", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                Text(
                                    text = activeRange,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    fontWeight = FontWeight.Medium,
                                    color = style.text
                                )
                                Text("·", style = MaterialTheme.typography.labelSmall, color = style.text3)
                                Text(
                                    text = "${activeDuration}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                            if (activeTimerSnap != null) {
                                CairnTagBadge(
                                    text = activeTimerSnap.formattedRemaining,
                                    isEmber = true
                                )
                            }
                        }

                        Text(
                            text = activeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val isPaused = active?.derived?.isPaused == true || runningTimer?.phase == "paused"
                                if (isPaused) {
                                    CairnPrimaryButton(
                                        onClick = {
                                            if (runningTimer != null) {
                                                viewModel.resumePersistedTimer()
                                                if (activeId != null && runningTimer.linkedBlockId != activeId) {
                                                    viewModel.resumeTimeBlock(activeId)
                                                }
                                            } else if (activeId != null) {
                                                viewModel.resumeTimeBlock(activeId)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Resume", style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    CairnSecondaryButton(
                                        onClick = {
                                            if (runningTimer != null) {
                                                viewModel.pausePersistedTimer()
                                                if (activeId != null && runningTimer.linkedBlockId != activeId) {
                                                    viewModel.pauseTimeBlock(activeId)
                                                }
                                            } else if (activeId != null) {
                                                viewModel.pauseTimeBlock(activeId)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Pause, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Pause", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                CairnPrimaryButton(
                                    onClick = {
                                        if (runningTimer != null) {
                                            viewModel.finishPersistedTimer()
                                            if (activeId != null && runningTimer.linkedBlockId != activeId) {
                                                viewModel.toggleCompleteTimeBlock(activeId)
                                            }
                                        } else if (activeId != null) {
                                            viewModel.toggleCompleteTimeBlock(activeId)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Complete", style = MaterialTheme.typography.labelMedium)
                                }
                                if (activeId != null) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.rescheduleTimeBlock(
                                                activeId,
                                                RescheduleTarget.OffsetMinutes(15, today)
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("+15m", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                CairnSecondaryButton(
                                    onClick = { viewModel.openFocusSession(activeId) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(CairnIcons.Timer, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Timer", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (activeId != null) {
                                Surface(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(style.controlCorner))
                                        .clickable(role = Role.Button) {
                                            frictionTarget = Triple(
                                                activeId,
                                                activeTitle,
                                                activeRange
                                            )
                                        }
                                        .semantics {
                                            contentDescription = "Log friction for $activeTitle"
                                        },
                                    shape = RoundedCornerShape(style.controlCorner),
                                    color = style.surface,
                                    border = BorderStroke(1.dp, style.line),
                                    tonalElevation = 0.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = CairnIcons.AlertTriangle,
                                            contentDescription = null,
                                            tint = style.text2,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // C. Morning / Afternoon / Evening Grouped Agenda Flow
                val periods = cmd.dayTimeline.timelinePeriods
                if (periods.isEmpty() && cmd.scheduleStatus == TodayScheduleStatus.EMPTY) {
                    CairnEmptyState(
                        title = "An open day",
                        message = "Your daily agenda is clear. Plan a gentle first block whenever you're ready.",
                        icon = CairnIcons.Sun,
                        categoryKey = "joy"
                    ) {
                        CairnPrimaryButton(
                            onClick = { showQuickAddModal = true },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Plan first block", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else {
                    periods.forEach { periodGroup ->
                        val groupEntries = periodGroup.entries.filter { entry ->
                            // Don't duplicate active nowBlock if it's already highlighted in-progress above
                            entry.block.id != active?.block?.id
                        }
                        val groupDuration = groupEntries.sumOf { it.derived.durationMinutes }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnEditorialDivider()
                            val periodCatKey = when (periodGroup.key.name.lowercase()) {
                                "morning" -> "joy"
                                "afternoon" -> "deep-work"
                                else -> "rest"
                            }
                            CairnSectionTitle(
                                title = "${periodGroup.label} · ${groupEntries.size}",
                                subtitle = when (periodGroup.key.name.lowercase()) {
                                    "morning" -> "Peak Focus Window · ${TimeBlockLifecycleEngine.formatDurationMinsShort(groupDuration)}"
                                    "afternoon" -> "Solar Flow & Dip · ${TimeBlockLifecycleEngine.formatDurationMinsShort(groupDuration)}"
                                    else -> "Wind-Down & Rest · ${TimeBlockLifecycleEngine.formatDurationMinsShort(groupDuration)}"
                                },
                                categoryKey = periodCatKey,
                                icon = when (periodGroup.key.name.lowercase()) {
                                    "morning" -> CairnIcons.Sun
                                    "afternoon" -> CairnIcons.Clock
                                    else -> CairnIcons.Moon
                                }
                            )

                            if (groupEntries.isEmpty()) {
                                Text(
                                    text = "No remaining blocks in this window.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2,
                                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                                )
                            } else {
                                groupEntries.forEach { entry ->
                                    // Gap / Buffer Cushion before block
                                    if (entry.gapBeforeMinutes >= 15 && entry.gapStartTime != null) {
                                        Surface(
                                            shape = RoundedCornerShape(style.smallCorner),
                                            color = style.surfaceSunken,
                                            border = BorderStroke(1.dp, style.line),
                                            tonalElevation = 0.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(style.smallCorner))
                                                .clickable {
                                                    viewModel.openCreateTimeBlockAtSlot(entry.gapStartTime)
                                                    onNavigate(SanctuaryRoute.TIME_BLOCK)
                                                }
                                                .semantics {
                                                    contentDescription = "${entry.gapBeforeMinutes} minute cushion at ${entry.gapStartTime}. Tap to place block."
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${entry.gapStartTime} · ${entry.gapBeforeMinutes}m open cushion",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                                    color = style.text2
                                                )
                                                Text(
                                                    text = "+ Fill slot",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = style.emberText
                                                )
                                            }
                                        }
                                    }

                                    // Color-Coded Agenda Block Card with crisp primary actions + Move/Friction menu
                                    val isExpanded = expandedAgendaBlockId == entry.block.id
                                    val blockPal = style.categoryPalette(entry.block.category)
                                    val isBlockActiveNow = entry.derived.canonicalState == CanonicalBlockState.ACTIVE && !entry.derived.isPaused
                                    val isBlockDone = entry.derived.canonicalState == CanonicalBlockState.COMPLETED
                                    var showBlockMenu by remember(entry.block.id) { mutableStateOf(false) }
                                    CairnTimelineBlockSurface(
                                        categoryKey = entry.block.category,
                                        isActiveNow = isBlockActiveNow,
                                        isCompleted = isBlockDone
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    CategoryIconTile(
                                                        category = entry.block.category,
                                                        size = CategoryTileSize.SM
                                                    )
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = entry.block.title,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = style.text,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = "${entry.derived.timeRangeLabel} · ${entry.derived.durationMinutes}m",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                                                color = blockPal.ink
                                                            )
                                                            CairnStatusDot(
                                                                label = when {
                                                                    isBlockActiveNow -> "Active"
                                                                    entry.derived.isPaused -> "Paused"
                                                                    isBlockDone -> "Done"
                                                                    else -> "Planned"
                                                                },
                                                                tone = when {
                                                                    isBlockActiveNow -> CairnStatusTone.ACTIVE
                                                                    entry.derived.isPaused -> CairnStatusTone.WARN
                                                                    isBlockDone -> CairnStatusTone.COMPLETED
                                                                    else -> CairnStatusTone.PLANNED
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(Modifier.width(6.dp))
                                                CairnTagBadge(
                                                    text = entry.block.category.replace("-", " "),
                                                    tint = blockPal.ink,
                                                    background = blockPal.soft,
                                                    border = blockPal.border
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val isBlockRunning = entry.derived.canonicalState == CanonicalBlockState.ACTIVE && !entry.derived.isPaused
                                                if (isBlockRunning) {
                                                    CairnSecondaryButton(
                                                        onClick = { viewModel.pauseTimeBlock(entry.block.id) },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                    ) {
                                                        Icon(CairnIcons.Pause, contentDescription = null, modifier = Modifier.size(13.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Pause", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                } else {
                                                    CairnPrimaryButton(
                                                        onClick = {
                                                            if (entry.derived.isPaused) {
                                                                viewModel.resumeTimeBlock(entry.block.id)
                                                            } else {
                                                                viewModel.startTimeBlock(entry.block.id)
                                                            }
                                                        },
                                                        containerColor = blockPal.main,
                                                        contentColor = style.onEmber,
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                    ) {
                                                        Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(13.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (entry.derived.isPaused) "Resume" else "Start", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                                CairnSecondaryButton(
                                                    onClick = { viewModel.toggleCompleteTimeBlock(entry.block.id) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) {
                                                    Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Complete", style = MaterialTheme.typography.labelSmall)
                                                }
                                                if (entry.block.linkedEntityType == "fieldbook" && !entry.block.linkedEntityId.isNullOrBlank()) {
                                                    CairnSecondaryButton(
                                                        onClick = {
                                                            viewModel.startFieldbookStepMode(entry.block.linkedEntityId, entry.block.id)
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) {
                                                        Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(13.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Steps", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                                Box {
                                                    IconButton(
                                                        onClick = { showBlockMenu = true },
                                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = CairnIcons.MoreHorizontal,
                                                            contentDescription = "More options for ${entry.block.title}",
                                                            tint = style.text2,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    DropdownMenu(
                                                        expanded = showBlockMenu,
                                                        onDismissRequest = { showBlockMenu = false }
                                                    ) {
                                                        DropdownMenuItem(
                                                            text = { Text(if (isExpanded) "Hide reschedule options" else "Move / Reschedule") },
                                                            onClick = {
                                                                showBlockMenu = false
                                                                expandedAgendaBlockId = if (isExpanded) null else entry.block.id
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Log friction") },
                                                            onClick = {
                                                                showBlockMenu = false
                                                                frictionTarget = Triple(
                                                                    entry.block.id,
                                                                    entry.block.title,
                                                                    entry.derived.timeRangeLabel
                                                                )
                                                            }
                                                        )
                                                    }
                                                }
                                            }

                                            AnimatedVisibility(
                                                visible = isExpanded,
                                                enter = if (style.reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                                                exit = if (style.reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically()
                                            ) {
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    CairnSecondaryButton(
                                                        onClick = {
                                                            viewModel.rescheduleTimeBlock(
                                                                entry.block.id,
                                                                RescheduleTarget.OffsetMinutes(15, today)
                                                            )
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Text("+15m", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                    CairnSecondaryButton(
                                                        onClick = {
                                                            viewModel.rescheduleTimeBlock(
                                                                entry.block.id,
                                                                RescheduleTarget.OffsetMinutes(30, today)
                                                            )
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Text("+30m", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                    CairnSecondaryButton(
                                                        onClick = {
                                                            viewModel.rescheduleTimeBlock(
                                                                entry.block.id,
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
                                                        onClick = {
                                                            viewModel.rescheduleTimeBlock(
                                                                entry.block.id,
                                                                RescheduleTarget.Recover15m(
                                                                    startTime = TimeBlockLifecycleEngine.formatMinutesToHHMM(nowMinutes),
                                                                    todayStr = today,
                                                                    nowMinutes = nowMinutes
                                                                )
                                                            )
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Text("Recover 15m", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                                                    }
                                                    CairnSecondaryButton(
                                                        onClick = { viewModel.openFocusSession(entry.block.id) },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Icon(CairnIcons.Timer, contentDescription = null, modifier = Modifier.size(13.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Timer", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // D. Recovery Items Banner (Non-punitive Catch-Up)
                val recoveryItems = cmd.recoveryBlocks
                if (recoveryItems.isNotEmpty()) {
                    CairnSunkenBox(borderColor = style.warn.copy(alpha = 0.5f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Calm Recovery (${recoveryItems.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = style.warn
                            )
                            Text(
                                text = "Adjust without penalty",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        val recSlice = if (showAllRecovery) recoveryItems else recoveryItems.take(2)
                        recSlice.forEach { recEntry ->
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
                                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.startTimeBlock(recEntry.block.id) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text("Start", style = MaterialTheme.typography.labelSmall)
                                    }
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.rescheduleTimeBlock(
                                                recEntry.block.id,
                                                RescheduleTarget.Recover15m(
                                                    startTime = TimeBlockLifecycleEngine.formatMinutesToHHMM(nowMinutes),
                                                    todayStr = today,
                                                    nowMinutes = nowMinutes
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text("15m Recover", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                                    }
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
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text("Next Slot", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        if (recoveryItems.size > 2) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable { showAllRecovery = !showAllRecovery }
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = if (showAllRecovery) "Show fewer" else "Show all ${recoveryItems.size} calm recovery items",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.emberText
                                )
                            }
                        }
                    }
                }

                // E. Unscheduled & Flexible Items Drawer
                if (cmd.unscheduledBlocks.isNotEmpty()) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnSectionTitle(
                            title = "Unscheduled Stones",
                            categoryKey = "systems",
                            icon = CairnIcons.Clock,
                            badgeText = "${cmd.unscheduledBlocks.size}",
                            modifier = Modifier.weight(1f)
                        )
                        CairnSecondaryButton(
                            onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Manage in Plan", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    val unschedCap = if (cmd.lowEnergyMode) 2 else 3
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

                // F. Completed Items Collapsible
                if (cmd.completedBlocks.isNotEmpty()) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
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
                                text = "Completed today · ${cmd.completedBlocks.size} done",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = style.ok
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (showCompletedBlocks) "Hide" else "Show",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                                Icon(
                                    if (showCompletedBlocks) CairnIcons.ChevronDown else CairnIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = style.text2,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = showCompletedBlocks,
                        enter = if (style.reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                        exit = if (style.reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            cmd.completedBlocks.forEach { item ->
                                CompletedAgendaRow(
                                    item = item,
                                    onReopen = { viewModel.toggleCompleteTimeBlock(item.block.id) }
                                )
                            }
                        }
                    }
                }

                if (cmd.dueRecallCount > 0) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    val topDueTitle = cmd.dueLearnedItems.firstOrNull()?.title ?: "Active Recall Review"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .background(style.surfaceSunken),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CairnIcons.Brain,
                                    contentDescription = null,
                                    tint = style.text,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Recall Due · ${cmd.dueRecallCount} item${if (cmd.dueRecallCount > 1) "s" else ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = CairnMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text2
                                )
                                Text(
                                    text = topDueTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        CairnPrimaryButton(
                            onClick = { onNavigateGrowth(GrowthHub.RECALL) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text("Review", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.width(4.dp))
                            Icon(CairnIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                if (nextReminder != null) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable(role = Role.Button) { onNavigate(SanctuaryRoute.REMINDERS) }
                            .padding(vertical = 4.dp)
                            .semantics {
                                contentDescription = "Open reminder ${nextReminder.first}"
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .background(style.emberSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CairnIcons.Bell,
                                    contentDescription = null,
                                    tint = style.emberText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Next Cue · ${nextReminder.second}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = CairnMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.emberText
                                )
                                Text(
                                    text = nextReminder.first,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = CairnIcons.ChevronRight,
                            contentDescription = null,
                            tint = style.text2,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        }

        // 4b. Cross-Hub Daily Priorities (live feed from Calisthenics, Library, Roadmap, Relationships, and Recall)
        if (activeHomeTab == TodayHomeTab.HUBS) {
        item(key = "cross-hub-actions") {
            val crossHubActions = remember(appState, today) {
                CrossHubSynergyEngine.computeTodayCrossHubActions(appState, today)
            }
            if (crossHubActions.isNotEmpty()) {
                var expandCrossHub by rememberSaveable(cmd.lowEnergyMode) { mutableStateOf(!cmd.lowEnergyMode) }
                SanctuarySectionCard(
                    title = "Cross-Hub Priorities (${crossHubActions.size})",
                    categoryKey = "learning",
                    icon = CairnIcons.Compass,
                    actionLabel = if (expandCrossHub) "Collapse" else "Show",
                    onAction = { expandCrossHub = !expandCrossHub }
                ) {
                    if (!expandCrossHub) {
                        Text(
                            text = "Low-energy mode active — ${crossHubActions.first().title} is ready whenever you want it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            crossHubActions.forEachIndexed { idx, act ->
                                CairnListRow(
                                    title = act.title,
                                    subtitle = "${act.categoryLabel} · ${act.subtitle}",
                                    showDivider = idx < crossHubActions.lastIndex,
                                    trailing = {
                                        CairnSecondaryButton(
                                            onClick = {
                                                when (act.routeKind) {
                                                    "workout_split" -> onNavigateGrowth(GrowthHub.BODY)
                                                    "reading", "course" -> onNavigateGrowth(GrowthHub.LIBRARY)
                                                    "roadmap" -> onNavigateGrowth(GrowthHub.ROADMAP)
                                                    "relationship" -> {
                                                        viewModel.openProgressionLabTab("impact")
                                                        onNavigate(SanctuaryRoute.GROWTH)
                                                    }
                                                    "recall" -> onNavigateGrowth(GrowthHub.RECALL)
                                                    "compassion" -> viewModel.openLifeToolkit(ToolkitTab.COMPASSION)
                                                    "evening_closure" -> viewModel.openEveningShutdown()
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(act.actionLabel, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // 4c. Calm Fieldbook Practice & Guide Cues (never a centerpiece or streak pressure)
        if (activeHomeTab == TodayHomeTab.PULSE) {
        item(key = "fieldbook-today-cues") {
            val fieldbookCues = remember(appState.fieldbookGuides, appState.timeBlocks, today) {
                FieldbookEngine.computeTodayFieldbookCues(appState, today)
            }
            if (fieldbookCues.isNotEmpty()) {
                SanctuarySectionCard(
                    title = "Fieldbook Guides Ready (${fieldbookCues.size})",
                    categoryKey = "learning",
                    icon = CairnIcons.BookOpen,
                    actionLabel = "Fieldbook",
                    onAction = { viewModel.openFieldbook() }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        fieldbookCues.take(3).forEach { cue ->
                            CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${FieldbookEngine.shapeMeta(cue.guide.shape).label} · ${cue.reasonLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            fontWeight = FontWeight.Medium,
                                            color = style.emberText
                                        )
                                        Text(
                                            text = cue.guide.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = style.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (cue.guide.whenToUse.isNotBlank()) {
                                            Text(
                                                text = cue.guide.whenToUse,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.text2,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CairnSecondaryButton(
                                            onClick = { viewModel.openFieldbook(cue.guide.id) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Text("Open", style = MaterialTheme.typography.labelSmall)
                                        }
                                        if (FieldbookEngine.buildStepSequence(appState.fieldbookGuides.orEmpty(), cue.guide).isNotEmpty()) {
                                            CairnPrimaryButton(
                                                onClick = { viewModel.startFieldbookStepMode(cue.guide.id) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Text("Steps", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // 5. Life Toolkit Grid + Quick Access Grid (HUBS tab)
        if (activeHomeTab == TodayHomeTab.HUBS) {
        item(key = "life-toolkit-grid") {
            SanctuarySectionCard(
                title = "Life Toolkit",
                subtitle = "Six quick mental clarity & regulation resetters",
                categoryKey = "relationships",
                icon = CairnIcons.Grid2x2,
                actionLabel = "All Tools",
                onAction = { viewModel.openLifeToolkit(ToolkitTab.DUMP) }
            ) {
                val toolkitItems = listOf(
                    Triple(ToolkitTab.DUMP, "Brain Dump" to "Clear loops → inbox", "learning" to CairnIcons.Brain),
                    Triple(ToolkitTab.MATRIX, "2×2 Sort" to "Pick what matters", "systems" to CairnIcons.Grid2x2),
                    Triple(ToolkitTab.RESET, "State Reset" to "2–4m energy shift", "health" to CairnIcons.Wind),
                    Triple(ToolkitTab.DECIDE, "Decide" to "Weigh two paths", "deep-work" to CairnIcons.Scale),
                    Triple(ToolkitTab.COMPASSION, "Kindness" to "Self-compassion pause", "relationships" to CairnIcons.Heart),
                    Triple(ToolkitTab.BOUNDARIES, "Boundaries" to "Warm copyable scripts", "joy" to CairnIcons.HeartHandshake)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    toolkitItems.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (tab, copy, stylePair) ->
                                val (catKey, iconVec) = stylePair
                                val pal = style.categoryPalette(catKey)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(style.cardCorner))
                                        .clickable(role = Role.Button) { viewModel.openLifeToolkit(tab) }
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = "${copy.first}: ${copy.second}"
                                        },
                                    shape = RoundedCornerShape(style.cardCorner),
                                    color = style.surface,
                                    border = BorderStroke(1.dp, pal.border),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        CategoryIconTile(
                                            category = catKey,
                                            size = CategoryTileSize.SM
                                        ) { tint ->
                                            Icon(
                                                imageVector = iconVec,
                                                contentDescription = null,
                                                tint = tint,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = copy.first,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = style.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = copy.second,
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
                }
            }
        }
        item(key = "quick-access") {
            SanctuarySectionCard(
                title = "Quick Access",
                actionLabel = "Quick Add",
                onAction = { showQuickAddModal = true },
                categoryKey = "systems",
                icon = CairnIcons.LayoutGrid
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAccessTile(
                        title = "Systems",
                        subtitle = "${cmd.quickStats.activeSystems} active",
                        icon = CairnIcons.SlidersHorizontal,
                        categoryKey = "systems",
                        onClick = { onNavigateGrowth(GrowthHub.SYSTEMS) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Time Block",
                        subtitle = "${cmd.quickStats.openBlocks} open",
                        icon = CairnIcons.Clock,
                        categoryKey = "deep-work",
                        onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Recall",
                        subtitle = "${cmd.quickStats.dueRecall} due",
                        icon = CairnIcons.Brain,
                        categoryKey = "learning",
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
                        subtitle = "${cmd.quickStats.mindMapNodes} nodes",
                        icon = CairnIcons.Compass,
                        categoryKey = "learning",
                        onClick = { onNavigateGrowth(GrowthHub.MINDMAP) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Journal Hub",
                        subtitle = "${cmd.quickStats.journalTodayCount} today",
                        icon = CairnIcons.BookOpen,
                        categoryKey = "rest",
                        onClick = { onNavigate(SanctuaryRoute.REFLECT) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Alerts",
                        subtitle = "${cmd.quickStats.pendingAlerts} active",
                        icon = CairnIcons.Bell,
                        categoryKey = "joy",
                        onClick = { onNavigate(SanctuaryRoute.REMINDERS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5a-2. Life Atlas Unified Life Hub Pulse (calm 1-tap gateway to 120+ IRL trackers, vitals, assets & skills)
        item(key = "life-atlas-pulse") {
            val atlasSummary = remember(appState.lifeAtlasItems, appState.lifeAtlasLogs, today) {
                LifeAtlasEngine.buildSummary(appState, today)
            }
            val attentionCount = atlasSummary.dueOrOverdueCount
            val atlasPal = style.categoryPalette("systems")
            val subtitleText = when {
                atlasSummary.totalActive == 0 ->
                    "Track 120+ IRL essentials, bills, upkeep, vitals & skills"
                attentionCount > 0 ->
                    "${atlasSummary.totalActive} tracked · $attentionCount need attention · ${atlasSummary.loggedTodayCount} logged today"
                else ->
                    "${atlasSummary.totalActive} tracked across ${atlasSummary.realmsCoveredCount} realms · ${atlasSummary.loggedTodayCount} logged today"
            }
            val pulseDesc = "Open Life Atlas. $subtitleText"
            CairnCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(style.cardCorner))
                    .semantics(mergeDescendants = true) {
                        contentDescription = pulseDesc
                    }
                    .clickable(role = Role.Button) { onNavigateGrowth(GrowthHub.LIFE_ATLAS) },
                borderColor = atlasPal.border,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CategoryIconTile(
                        category = "systems",
                        size = CategoryTileSize.MD
                    ) { tint ->
                        Icon(
                            imageVector = CairnIcons.LayoutGrid,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Life Atlas",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            if (attentionCount > 0) {
                                CairnTagBadge(
                                    text = "$attentionCount due",
                                    tint = atlasPal.ink,
                                    background = atlasPal.soft,
                                    border = atlasPal.border
                                )
                            } else if (atlasSummary.totalActive == 0) {
                                Text(
                                    text = "120+ blueprints",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text3
                                )
                            }
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = CairnIcons.ChevronRight,
                        contentDescription = null,
                        tint = atlasPal.main,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        }

        // 5b. Weekly Quests & Rest-Day Shield Strip (subtle, zero-clutter progression pulse)
        if (activeHomeTab == TodayHomeTab.PULSE) {
        val quests = appState.weeklyQuests
        val shieldEligible = appState.restDayTokens > 0 && today !in appState.usedRestDays
        if (quests.isNotEmpty() || shieldEligible) {
            item(key = "weekly-quests-strip") {
                val claimableCount = quests.count { it.isCompleted && !it.isClaimed }
                val activeCount = quests.count { !it.isClaimed }
                SanctuarySectionCard(
                    title = if (claimableCount > 0) "Weekly Quests · $claimableCount Ready" else "Weekly Quests ($activeCount Open)",
                    categoryKey = "joy",
                    icon = CairnIcons.Award,
                    actionLabel = "Reward Store",
                    onAction = { viewModel.setRewardStoreOpen(true) }
                ) {
                    if (shieldEligible) {
                        CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(CairnIcons.ShieldCheck, contentDescription = null, tint = style.ok, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${appState.restDayTokens} Rest-Day Shield ready to protect streaks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                }
                                CairnSecondaryButton(
                                    onClick = { viewModel.useRestDayToken() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Use Shield", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    quests.sortedByDescending { it.isCompleted && !it.isClaimed }.take(3).forEach { quest ->
                        val frac = (quest.currentProgress.toFloat() / quest.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                        CairnSunkenBox(
                            contentPadding = PaddingValues(10.dp),
                            borderColor = if (quest.isCompleted && !quest.isClaimed) style.ember.copy(alpha = 0.45f) else style.line
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = CairnIcons.forEmojiOrKey(quest.icon),
                                            contentDescription = null,
                                            tint = style.emberText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = quest.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${quest.currentProgress}/${quest.targetCount} · +${quest.rewardXp} XP · +${quest.rewardCoins} 🪙",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                        color = style.text2
                                    )
                                    CairnProgressTrack(
                                        progress = frac,
                                        height = 5.dp,
                                        trackColor = style.surface,
                                        indicatorColor = if (quest.isCompleted) style.ok else style.sage,
                                        contentDescriptionText = "${quest.title}: ${quest.currentProgress} of ${quest.targetCount}"
                                    )
                                }
                                when {
                                    quest.isClaimed -> CairnTagBadge(text = "Claimed")
                                    quest.isCompleted -> CairnPrimaryButton(
                                        onClick = { viewModel.claimWeeklyQuest(quest.id) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Claim", style = MaterialTheme.typography.labelSmall)
                                    }
                                    else -> CairnTagBadge(
                                        text = "${quest.currentProgress}/${quest.targetCount}",
                                        isEmber = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // 5c. Whole-Life 16-Domain Readiness & Next Leverage Card (HUBS tab)
        if (activeHomeTab == TodayHomeTab.HUBS) {
        item(key = "whole-life-portfolio-card") {
            val wlSummary = remember(appState) { WholeLifeDomainEngine.computePortfolioSummary(appState, System.currentTimeMillis()) }
            val nextDom = wlSummary.bottleneckDomain
            SanctuarySectionCard(
                title = "16 Whole-Life Domains · ${wlSummary.avgEvidenceIndexPct}% Evidence",
                subtitle = "${wlSummary.completedLessonsCount}/${wlSummary.totalLessonsCount} lessons · ${wlSummary.masteredExercisesCount}/16 checks · ${wlSummary.evidenceBackedDomainsCount}/16 evidence-backed",
                categoryKey = "learning",
                icon = CairnIcons.Globe,
                actionLabel = "Open Atlas",
                onAction = { onNavigateGrowth(GrowthHub.DOMAINS) }
            ) {
                if (nextDom != null) {
                    Text(
                        text = "Next focus: ${nextDom.domain.shortTitle} (${nextDom.evidenceIndexPct}% evidence · ${nextDom.assessmentStateLabel}) — ${nextDom.nextStepHint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                CairnSecondaryButton(
                    onClick = { onNavigateGrowth(GrowthHub.DOMAINS) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open 16 Whole-Life Domains", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        }

        // 6. Offline Plugins & Visual Builder Card (matches Preview)
        if (activeHomeTab == TodayHomeTab.HUBS) {
        item(key = "plugins-launcher") {
            SanctuarySectionCard(
                title = "Plugins & Builder (${enabledPlugins.size})",
                categoryKey = "systems",
                icon = CairnIcons.Puzzle,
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
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val visiblePlugins = enabledPlugins.take(3)
                        visiblePlugins.forEachIndexed { idx, plugin ->
                            CairnListRow(
                                title = plugin.displayName.ifBlank { plugin.pluginId },
                                subtitle = "v${plugin.activeVersion} · Open dedicated runner slot",
                                showDivider = idx < visiblePlugins.lastIndex,
                                onClick = {
                                    viewModel.openPluginRunner(plugin.pluginId)
                                    onNavigate(SanctuaryRoute.PLUGIN_DETAIL)
                                },
                                trailing = {
                                    Icon(
                                        CairnIcons.ChevronRight,
                                        contentDescription = "Open ${plugin.displayName}",
                                        tint = style.emberText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 6b. Phase 6 Tier-3 Isolated Host Plugin Slots & Federated Offline Search
        if (todaySlotContributions.isNotEmpty() || quickActionSlotContributions.isNotEmpty() || searchProviderCount > 0) {
            item(key = "today-host-plugin-slots") {
                Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
                    BoundIsolatedHostSlotSection(
                        slotId = PluginSlotId.HOME_CARD.id,
                        contributions = todaySlotContributions,
                        viewModel = viewModel,
                        onNavigate = onNavigate
                    )
                    BoundIsolatedHostSlotSection(
                        slotId = PluginSlotId.QUICK_ACTION.id,
                        contributions = quickActionSlotContributions,
                        viewModel = viewModel,
                        onNavigate = onNavigate
                    )
                    BoundFederatedPluginSearchSection(
                        viewModel = viewModel,
                        onNavigate = onNavigate
                    )
                }
            }
        }

        val todayV2Plugins = pluginV2Registry.filter {
            it.enabled && com.selfcarehero.nativeapp.plugins.PluginPlacementOption.TODAY_CARD.id in it.activePlacements
        }
        if (todayV2Plugins.isNotEmpty()) {
            item(key = "today-plugin-v2-cards") {
                SanctuarySectionCard(
                    title = "Plugin Workspaces",
                    categoryKey = "learning",
                    icon = CairnIcons.Layers,
                    actionLabel = "All Plugins",
                    onAction = { onNavigate(SanctuaryRoute.PLUGINS) }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        todayV2Plugins.forEachIndexed { idx, plug ->
                            CairnListRow(
                                title = plug.name,
                                subtitle = plug.description.takeIf { it.isNotBlank() },
                                showDivider = idx < todayV2Plugins.lastIndex,
                                onClick = {
                                    viewModel.openPluginWorkspaceV2(plug.pluginId)
                                    onNavigate(SanctuaryRoute.PLUGIN_DETAIL)
                                },
                                trailing = {
                                    Icon(
                                        CairnIcons.ChevronRight,
                                        contentDescription = "Open ${plug.name}",
                                        tint = style.emberText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
        }

        // 7. More for Today (Horizons, Mode/Mood, Practices, Growth & Ritual)
        if (activeHomeTab == TodayHomeTab.AGENDA) {
        item(key = "more-for-today") {
            val horizons = appState.futureHorizonPlans.orEmpty().sortedBy { it.startDate }
            SanctuarySectionCard(
                title = "More for Today",
                categoryKey = "systems",
                icon = CairnIcons.Sparkles,
                actionLabel = if (showMoreForToday) "Hide" else "Open",
                onAction = { showMoreForToday = !showMoreForToday }
            ) {
                Text(
                    text = "Practices $habitsDoneCount/${habits.size} · Horizons ${horizons.size} · Growth & Ritual",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                AnimatedVisibility(
                    visible = showMoreForToday,
                    enter = if (style.reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                    exit = if (style.reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(thickness = 1.dp, color = style.line)

                        // Future Horizon Plans
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CairnSectionTitle(
                                    title = "Future Horizons",
                                    categoryKey = "deep-work",
                                    icon = CairnIcons.Calendar,
                                    badgeText = "${horizons.size}",
                                    modifier = Modifier.weight(1f)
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
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(CairnIcons.Calendar, contentDescription = null, tint = style.emberText, modifier = Modifier.size(16.dp))
                                                    Text(
                                                        text = plan.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = style.text,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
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
                            CairnSectionTitle(
                                title = "Quick Mood Check-In",
                                categoryKey = "rest",
                                icon = CairnIcons.Heart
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
                                                tags = listOf("checkin"),
                                                entryType = com.selfcarehero.nativeapp.domain.JournalEntryType.QUICK_MOOD.id,
                                                awardReward = false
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
                            CairnSectionTitle(
                                title = "Today's Practices",
                                categoryKey = "health",
                                icon = CairnIcons.CheckCircle2,
                                badgeText = "$habitsDoneCount/${habits.size}",
                                modifier = Modifier.weight(1f)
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
                                    CairnSectionTitle(
                                        title = "Growth Snapshot",
                                        categoryKey = "learning",
                                        icon = CairnIcons.TrendingUp,
                                        modifier = Modifier.weight(1f)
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

                        val savedWisdomCount = appState.learnedItems.orEmpty().size
                        if (savedWisdomCount > 0) {
                            CairnSunkenBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .clickable(role = Role.Button) {
                                        onNavigateGrowth(GrowthHub.THINGS_LEARNED)
                                    }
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
                                        Icon(
                                            imageVector = CairnIcons.BookOpen,
                                            contentDescription = null,
                                            tint = style.text2,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Open Wisdom Archive ($savedWisdomCount saved notes)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = style.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = CairnIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = style.text2,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Guided Routine Rituals & Breath Pacer
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnSectionTitle(
                                title = "Guided Rituals",
                                categoryKey = "rest",
                                icon = CairnIcons.Wind
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CairnSecondaryButton(
                                    onClick = { viewModel.setBreathPacerOpen(true) },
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
                        id = DateTimeUtils.nextUniqueId("hor", now),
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
                        id = DateTimeUtils.nextUniqueId("hor", now),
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
    modifier: Modifier = Modifier,
    categoryKey: String = "systems"
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    Surface(
        modifier = modifier
            .heightIn(min = 82.dp)
            .clip(RoundedCornerShape(style.controlCorner))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surface,
        border = BorderStroke(1.dp, pal.border),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CategoryIconTile(category = categoryKey, size = CategoryTileSize.SM) { tint ->
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
            }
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
                color = pal.ink.copy(alpha = 0.85f),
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
private fun CompletedAgendaRow(
    item: UnscheduledAgendaItem,
    onReopen: () -> Unit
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
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable(role = Role.Button, onClick = onReopen)
                    .padding(horizontal = 10.dp)
                    .semantics {
                        contentDescription = "Reopen ${item.block.title}"
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Reopen",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = style.emberText
                )
            }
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
    categoryKey: String? = null,
    icon: ImageVector? = null,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pal = categoryKey?.let { style.categoryPalette(it) }
    CairnCard(borderColor = pal?.border ?: style.line) {
        if (categoryKey != null) {
            CairnSectionTitle(
                title = title,
                subtitle = subtitle,
                categoryKey = categoryKey,
                icon = icon,
                trailingActionLabel = actionLabel,
                onTrailingAction = onAction
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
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
        }
        content()
    }
}
