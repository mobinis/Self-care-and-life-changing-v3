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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.DailyCommandCenterEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.HabitNode
import com.selfcarehero.nativeapp.domain.HeroPillar
import com.selfcarehero.nativeapp.domain.ProgressionEngine
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.RoutineTemplate
import com.selfcarehero.nativeapp.domain.ThemePreference
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimelineBlockEntry
import com.selfcarehero.nativeapp.services.AlarmReliabilityAudit
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSlider
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.TodayPluginsWidget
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
    appState: AppState,
    alarmAudit: AlarmReliabilityAudit,
    viewModel: SanctuaryViewModel,
    onOpenTimeBlocking: () -> Unit,
    onOpenTimeBlockingNow: () -> Unit = onOpenTimeBlocking,
    onOpenTimeBlockingPlan: () -> Unit = onOpenTimeBlocking,
    onOpenTimeBlockingReview: () -> Unit = onOpenTimeBlocking,
    onOpenGrowth: () -> Unit,
    onOpenSystemsHub: () -> Unit,
    onOpenRecall: () -> Unit,
    onOpenMindMap: () -> Unit,
    onOpenReflect: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenPluginDetail: (String) -> Unit,
    onOpenAlarmHealth: () -> Unit,
    onOpenOemGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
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

    val cmd = remember(appState, today, nowMinutes) {
        DailyCommandCenterEngine.compute(appState, today, nowMinutes)
    }
    val progression = remember(appState.xp, appState.dailyThreeStreak.cur) {
        ProgressionEngine.computeUserProgress(appState.xp, appState.dailyThreeStreak.cur)
    }
    val welcomeBackOffer = remember(appState.lastActiveDate, today) {
        ProgressionEngine.checkWelcomeBackOffer(appState.lastActiveDate, today)
    }

    var showMoreForToday by rememberSaveable { mutableStateOf(false) }
    var showAllRecovery by rememberSaveable { mutableStateOf(false) }
    var showCompletedBlocks by rememberSaveable { mutableStateOf(false) }
    var showCompletedHabits by rememberSaveable { mutableStateOf(true) }

    var showQuickAddModal by rememberSaveable { mutableStateOf(false) }
    var frictionTarget by remember { mutableStateOf<Triple<String, String, String?>?>(null) }
    var showHorizonModal by rememberSaveable { mutableStateOf(false) }
    var editingHorizonPlan by remember { mutableStateOf<FutureHorizonPlan?>(null) }
    var showBreathModal by rememberSaveable { mutableStateOf(false) }
    var activeRoutine by remember { mutableStateOf<RoutineTemplate?>(null) }
    var confirmDeleteHorizonId by remember { mutableStateOf<String?>(null) }
    var pastLogBlockTarget by remember { mutableStateOf<com.selfcarehero.nativeapp.domain.TimeBlockTask?>(null) }

    val activeTimerState by viewModel.activeTimerState.collectAsState()
    val customRoutines = remember {
        listOf(
            RoutineTemplate(
                id = "morning-ground",
                name = "Morning Grounding Flow",
                description = "Hydrate, 3 mindful breaths, and pick your anchor practice.",
                xpBonus = 25,
                steps = listOf(
                    com.selfcarehero.nativeapp.domain.RoutineStep("r1", "Glass of water", "Hydrate cleanly before screens", 45),
                    com.selfcarehero.nativeapp.domain.RoutineStep("r2", "Three slow breaths", "4s inhale, 6s exhale", 45),
                    com.selfcarehero.nativeapp.domain.RoutineStep("r3", "First minimum step", "Commit to your smallest daily focus", 60)
                )
            ),
            RoutineTemplate(
                id = "evening-unwind",
                name = "Evening Decompression",
                description = "Close open loops, capture one gratitude, and lower stimulation.",
                xpBonus = 30,
                steps = listOf(
                    com.selfcarehero.nativeapp.domain.RoutineStep("r4", "Clear mental tabs", "Write down what remains for tomorrow", 60),
                    com.selfcarehero.nativeapp.domain.RoutineStep("r5", "Gratitude note", "Name one quiet win from today", 45),
                    com.selfcarehero.nativeapp.domain.RoutineStep("r6", "Screen-off cue", "Step gently into rest", 45)
                )
            )
        )
    }

    val themePref = appState.themePreference ?: ThemePreference()
    val focusPresetName = when {
        themePref.accentPalette == "amber" -> "Warm Focus"
        themePref.density == "compact" -> "Compact Grid"
        else -> "Ink & Ember"
    }

    val hour = nowMinutes / 60
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    val habits = remember(appState.nodes, appState.mvdModeEnabled) {
        val all = appState.nodes.filter { !it.archived && !it.deleted }
        if (appState.mvdModeEnabled == true) all.filter { it.essential == true }.ifEmpty { all } else all
    }
    val todayEv = appState.ev[today].orEmpty()
    val habitsDoneCount = habits.count { h -> (todayEv[h.id] ?: 0) >= h.g }
    val latestMood = appState.moodLogs.lastOrNull()
    val pillars = appState.pillars.orEmpty()
    val tbState = appState.timeBlocks
    val tbCats = remember(tbState) { TimeBlockingEngine.resolveCategories(tbState) }
    val pastLogsForToday = remember(tbState, today) {
        tbState?.unplannedTimeLogs.orEmpty().filter { it.date == today }
    }

    val dueRecallCount = remember(appState.learned, appState.nodes, today) {
        val nowMs = System.currentTimeMillis()
        appState.learned.count { item ->
            val nextReview = item.srsNextReview ?: return@count false
            nextReview <= nowMs
        }
    }

    val nextReminder = remember(appState.advancedReminders, appState.rm) {
        val adv = appState.advancedReminders.orEmpty()
            .filter { it.enabled && it.paused != true }
            .sortedBy { it.time }
            .firstOrNull()
        if (adv != null) {
            adv.title to adv.time
        } else {
            val leg = appState.rm.filter { it.enabled }.sortedBy { it.time }.firstOrNull()
            leg?.let { it.title to it.time }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // 1. Contextual Banners (Ink & Ember flat cards)
        if (alarmAudit.requiresAttention) {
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
                        text = alarmAudit.headline,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CairnPrimaryButton(
                            onClick = onOpenAlarmHealth,
                            containerColor = style.danger,
                            contentColor = style.onEmber,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Fix Alarm Health", style = MaterialTheme.typography.labelMedium)
                        }
                        CairnSecondaryButton(
                            onClick = onOpenOemGuide,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Device Guide", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (cmd.lowEnergyMode || appState.mvdModeEnabled == true) {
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
                            onClick = { viewModel.toggleMvdMode() },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Turn Off", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (welcomeBackOffer != null) {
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
                            text = welcomeBackOffer.headline,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    Text(
                        text = welcomeBackOffer.subcopy,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnPrimaryButton(
                            onClick = { viewModel.activateWelcomeBackBoost() },
                            containerColor = style.ok,
                            contentColor = style.onEmber,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Activate 2× XP Boost", style = MaterialTheme.typography.labelMedium)
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.dismissWelcomeBackOffer() }
                        ) {
                            Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // 2. Greeting & Focus Command Card (TodayScreen.tsx Header Card)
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
                    Spacer(Modifier.width(12.dp))
                    CairnSunkenBox(
                        cornerRadius = style.controlCorner,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                CairnIcons.Flame,
                                contentDescription = "Streak",
                                tint = style.ember,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${appState.dailyThreeStreak.cur}d",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = CairnMonoFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }
                }

                // Inline active timer indicator if running
                if (activeTimerState.isRunning && activeTimerState.blockId != null) {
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
                                    text = "Timer running · ${activeTimerState.phase.uppercase()} (${activeTimerState.elapsedSeconds / 60}m elapsed)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            CairnSecondaryButton(
                                onClick = onOpenTimeBlockingNow,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Open Now", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = style.line)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Rest-Day Shields:",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        Text(
                            text = "${appState.restDayTokens}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.activateRestDayShield() },
                        enabled = !cmd.isRestDayActive && appState.restDayTokens > 0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(CairnIcons.Shield, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (cmd.isRestDayActive) "Protected Today" else "Use Shield",
                            style = MaterialTheme.typography.labelMedium
                        )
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
                onOpenSystemsHub = onOpenSystemsHub,
                onLogFriction = { id, name -> frictionTarget = Triple(id, name, null) },
                onOpenTimeBlocking = onOpenTimeBlocking
            )
        }

        // 4. Immediate Context Agenda
        item(key = "immediate-context") {
            SanctuarySectionCard(
                title = "IMMEDIATE CONTEXT",
                actionLabel = "Agenda View",
                onAction = onOpenTimeBlocking
            ) {
                val active = cmd.happeningNow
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
                                text = "${active.startTime} – ${active.endTime}",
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
                        if (active.hasBufferConflict) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(CairnIcons.AlertTriangle, contentDescription = null, tint = style.warn, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Back-to-back block — consider a 5m reset buffer",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.warn
                                )
                            }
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
                                onClick = onOpenTimeBlockingNow
                            ) {
                                Icon(CairnIcons.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Focus", style = MaterialTheme.typography.labelMedium)
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    frictionTarget = Triple(active.block.id, active.block.title, active.startTime)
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
                                    text = "UP NEXT · ${next.startTime} – ${next.endTime}",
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
                                onClick = onOpenTimeBlockingPlan,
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${recEntry.startTime} · ${recEntry.block.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = style.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.rescheduleTimeBlock(
                                                recEntry.block.id,
                                                RescheduleTarget.NextFree(dateStr = today, nowMinutes = nowMinutes, todayStr = today)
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
                                frictionTarget = Triple(entry.block.id, entry.block.title, entry.startTime)
                            }
                        )
                    }
                    if (cmd.plannedBlocks.size > plannedCap) {
                        CairnSecondaryButton(
                            onClick = onOpenTimeBlockingPlan,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("See all ${cmd.plannedBlocks.size} planned blocks", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (cmd.unscheduledTasks.isNotEmpty()) {
                    val unschedCap = if (cmd.lowEnergyMode) 2 else 4
                    Text(
                        text = "UNSCHEDULED BACKLOG (${cmd.unscheduledTasks.size})",
                        style = CairnSectionKicker,
                        color = style.text2
                    )
                    cmd.unscheduledTasks.take(unschedCap).forEach { task ->
                        UnscheduledTaskRow(
                            task = task,
                            onScheduleNextFree = { viewModel.scheduleConnectedTaskNextFree(task) },
                            onToggleComplete = { viewModel.toggleConnectedTask(task.id) }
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
                                onClick = onOpenTimeBlockingPlan,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Plan Schedule", style = MaterialTheme.typography.labelMedium)
                            }
                            CairnSecondaryButton(
                                onClick = onOpenTimeBlockingReview,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Log Past Time", style = MaterialTheme.typography.labelMedium)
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
                            cmd.completedBlocks.forEach { entry ->
                                CairSunkenRowDone(entry)
                            }
                        }
                    }
                }

                if (dueRecallCount > 0 || nextReminder != null) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (dueRecallCount > 0) {
                            CairnSunkenBox(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(style.controlCorner))
                                    .clickable { onOpenRecall() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(CairnIcons.Brain, contentDescription = null, tint = style.emberText, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "$dueRecallCount Recall Due",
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
                                    .clickable { onOpenReminders() }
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
                        subtitle = "${appState.systems.orEmpty().size} active",
                        icon = CairnIcons.SlidersHorizontal,
                        onClick = onOpenSystemsHub,
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Time Block",
                        subtitle = "${cmd.plannedBlocks.size + (if (cmd.happeningNow != null) 1 else 0)} today",
                        icon = CairnIcons.Clock,
                        onClick = onOpenTimeBlocking,
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Recall",
                        subtitle = if (dueRecallCount > 0) "$dueRecallCount due" else "Up to date",
                        icon = CairnIcons.Brain,
                        onClick = onOpenRecall,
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
                        onClick = onOpenMindMap,
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Reflect",
                        subtitle = if (latestMood != null) "Mood ${latestMood.mood}/5" else "Check-in",
                        icon = CairnIcons.BookOpen,
                        onClick = onOpenReflect,
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Alerts",
                        subtitle = nextReminder?.second ?: "Cues",
                        icon = CairnIcons.Bell,
                        onClick = onOpenReminders,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6. Future Horizon Plans
        item(key = "horizon-plans") {
            val horizons = appState.futurePlans.orEmpty().sortedBy { it.startDate }
            SanctuarySectionCard(
                title = "FUTURE HORIZONS",
                actionLabel = "+ Add Horizon",
                onAction = {
                    editingHorizonPlan = null
                    showHorizonModal = true
                }
            ) {
                if (horizons.isEmpty()) {
                    CairnSunkenBox {
                        Text(
                            text = "No upcoming milestones or events pinned yet.",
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
                                        text = "${plan.emoji ?: "🗓️"} ${plan.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(plan.startDate)
                                            if (plan.isRange == true && !plan.endDate.isNullOrBlank()) append(" → ${plan.endDate}")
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
        }

        // 7. Plugins Widget
        item(key = "plugins-widget") {
            TodayPluginsWidget(
                appState = appState,
                viewModel = viewModel,
                onOpenPlugins = onOpenPlugins,
                onOpenPluginDetail = onOpenPluginDetail
            )
        }

        // 8. More for Today (Collapsible Secondary Deck)
        item(key = "more-for-today") {
            SanctuarySectionCard(
                title = "MORE FOR TODAY",
                actionLabel = if (showMoreForToday) "Collapse" else "Expand",
                onAction = { showMoreForToday = !showMoreForToday }
            ) {
                Text(
                    text = "$habitsDoneCount/${habits.size} practices · Mood ${latestMood?.mood ?: "—"}/5 · ${if (appState.mvdModeEnabled == true) "MVD On" else "Standard Scope"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                AnimatedVisibility(visible = showMoreForToday) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                listOf(1 to "1", 2 to "2", 3 to "3", 4 to "4", 5 to "5").forEach { (score, label) ->
                                    CairnSelectChip(
                                        label = label,
                                        selected = latestMood?.mood == score,
                                        onClick = { viewModel.addMoodLog(score, emptyList(), "") },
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

                        val displayedHabits = if (showCompletedHabits) habits else habits.filter { (todayEv[it.id] ?: 0) < it.g }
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
                                        currentCount = todayEv[habit.id] ?: 0,
                                        onToggle = { viewModel.toggleHabit(habit.id) },
                                        onIncrement = { delta -> viewModel.incrementCountHabit(habit.id, delta) }
                                    )
                                }
                            }
                        }

                        // Growth Pillars Snapshot
                        if (pillars.isNotEmpty()) {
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
                                            .clickable { onOpenGrowth() }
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
                                pillars.take(3).forEach { pillar ->
                                    PillarSnapshotRow(
                                        pillar = pillar,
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
                                    onClick = { activeRoutine = customRoutines.firstOrNull() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Routine Flow (+${customRoutines.first().xpBonus} XP)", style = MaterialTheme.typography.labelMedium)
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
                viewModel.addHabit(name, emoji, ifThenAnchor = anchor, linkedCue = cue, essential = essential)
            },
            onSaveTask = { title, duration, todayDate ->
                viewModel.addConnectedTask(title, estimatedMinutes = duration, dateStr = todayDate)
            },
            onSaveHorizon = { title, startDate, isRange, endDate, startTime, loc ->
                viewModel.addFutureHorizonPlan(
                    title = title,
                    startDate = startDate,
                    isRange = isRange,
                    endDate = endDate,
                    startTime = startTime,
                    location = loc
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
                viewModel.logFrictionEvent(id, title, reason, adjustment)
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
                if (id == null) {
                    viewModel.addFutureHorizonPlan(
                        title = title,
                        startDate = startDate,
                        isRange = isRange,
                        endDate = endDate,
                        startTime = startTime,
                        location = loc
                    )
                } else {
                    viewModel.updateFutureHorizonPlan(id) { existing ->
                        existing.copy(
                            title = title,
                            startDate = startDate,
                            isRange = isRange,
                            endDate = endDate,
                            startTime = startTime,
                            location = loc
                        )
                    }
                }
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
            onComplete = { bonus ->
                viewModel.completeRoutineXp(bonus)
                activeRoutine = null
            }
        )
    }

    pastLogBlockTarget?.let { target ->
        UnplannedTimeLogDialog(
            dateStr = today,
            plannedTasks = tbState?.tasks.orEmpty(),
            categories = tbCats,
            initialLog = null,
            initialOriginBlockId = target.id,
            connectedTasks = appState.connectedTasks.orEmpty(),
            nodes = appState.nodes,
            onDismiss = { pastLogBlockTarget = null },
            onSave = { start, end, title, cat, notes ->
                viewModel.savePastTimeLog(
                    TimeBlockLifecycleEngine.PastTimeLogDraft(
                        date = today,
                        title = title,
                        category = cat,
                        timePrecision = "exact",
                        startTime = start,
                        endTime = end,
                        durationMinutes = 30,
                        origin = "planned",
                        linkedBlockId = target.id,
                        notes = notes
                    )
                )
            },
            onSaveDraft = { draft ->
                viewModel.savePastTimeLog(draft)
            }
        )
    }
}

@Composable
private fun QuickAccessTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
    entry: TimelineBlockEntry,
    categoryIcon: String,
    onToggle: () -> Unit,
    onLogFriction: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox(
        borderColor = if (entry.hasBufferConflict) style.warn.copy(alpha = 0.45f) else style.line
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${entry.startTime} – ${entry.endTime}",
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
private fun CairSunkenRowDone(entry: TimelineBlockEntry) {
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
                    text = entry.block.title,
                    style = MaterialTheme.typography.bodySmall,
                    textDecoration = TextDecoration.LineThrough,
                    color = style.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${entry.startTime}–${entry.endTime}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text2
            )
        }
    }
}

@Composable
private fun UnscheduledTaskRow(
    task: ConnectedTask,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Checkbox(
                    checked = task.completed,
                    onCheckedChange = { onToggleComplete() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = style.primary,
                        checkmarkColor = style.onPrimary,
                        uncheckedColor = style.lineStrong
                    )
                )
                Column {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (task.completed) style.text2 else style.text,
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                    )
                    Text(
                        text = "${task.estimatedMinutes}m",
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
    habit: HabitNode,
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
    pillar: HeroPillar,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pct = pillar.pct.coerceIn(0, 100)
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
