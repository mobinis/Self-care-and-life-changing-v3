package com.selfcarehero.nativeapp.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.AlmanacDayRhythm
import com.selfcarehero.nativeapp.domain.AlmanacTab
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.CircadianSleepEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAlmanacEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.UnplannedTimeLog
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnEmptyState
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSearchField
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnStatusDot
import com.selfcarehero.nativeapp.ui.components.CairnStatusTone
import com.selfcarehero.nativeapp.ui.components.CairnSubTabBar
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTimelineBlockSurface
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.components.Square24HourDayGrid
import com.selfcarehero.nativeapp.ui.components.categoryIconVector
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.SanctuaryStyleConfig
import com.selfcarehero.nativeapp.ui.theme.performIfEnabled
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private fun playGentleCue(soundEnabled: Boolean, isComplete: Boolean) {
    if (!soundEnabled) return
    val durationMs = if (isComplete) 180 else 100
    runCatching {
        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, if (isComplete) 50 else 38)
        tone.startTone(
            if (isComplete) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP,
            durationMs
        )
        Handler(Looper.getMainLooper()).postDelayed(
            { runCatching { tone.release() } },
            durationMs.toLong() + 100L
        )
    }
}

private fun skyPhaseColor(style: SanctuaryStyleConfig, id: String): Color = when (id) {
    "dawn_wake" -> style.skyDawn
    "cortisol_peak" -> style.skyPeak
    "flow_band" -> style.skyFlow
    "thermal_dip" -> style.skyDip
    "caffeine_cutoff" -> style.skyDusk
    else -> style.skyNight
}

private fun categoryAccentColor(style: SanctuaryStyleConfig, categoryId: String): Color =
    style.categoryPalette(TimeBlockingAlmanacEngine.canonicalCategoryKey(categoryId)).main

private fun categoryIcon(categoryId: String): ImageVector =
    categoryIconVector(TimeBlockingAlmanacEngine.canonicalCategoryKey(categoryId))

private fun categoryShortLabel(categoryId: String): String =
    when (TimeBlockingAlmanacEngine.canonicalCategoryKey(categoryId)) {
        "deep-work" -> "Craft"
        "health" -> "Vitality"
        "learning" -> "Learn"
        "relationships" -> "Care"
        "rest" -> "Rest"
        else -> "Systems"
    }

private val COZY_FILTER_KEYS = listOf(
    "all" to "All",
    "deep-work" to "Craft",
    "health" to "Vitality",
    "learning" to "Learn",
    "systems" to "Systems",
    "relationships" to "Care",
    "joy" to "Joy",
    "rest" to "Rest"
)

@Composable
fun AlmanacBottomTabBar(
    activeTab: AlmanacTab,
    inboxCount: Int,
    onSelectTab: (AlmanacTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        color = style.surface,
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CairnEditorialDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AlmanacTab.entries.forEach { tab ->
                    val isSelected = activeTab == tab
                    val (icon, tabCategory) = when (tab) {
                        AlmanacTab.TODAY -> CairnIcons.Clock to "deep-work"
                        AlmanacTab.WEEK -> CairnIcons.Calendar to "learning"
                        AlmanacTab.MONTH -> CairnIcons.LayoutGrid to "health"
                        AlmanacTab.INBOX -> CairnIcons.FolderInput to "joy"
                        AlmanacTab.REVIEW -> CairnIcons.BarChart3 to "systems"
                    }
                    val pal = style.categoryPalette(tabCategory)
                    val label = if (tab == AlmanacTab.INBOX && inboxCount > 0) {
                        "${tab.label} ($inboxCount)"
                    } else {
                        tab.label
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable { onSelectTab(tab) }
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isSelected) pal.soft else Color.Transparent)
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) pal.border else Color.Transparent,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) pal.main else style.text2,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) pal.ink else style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AlmanacHeaderCard(
    selectedDate: String,
    today: String,
    activeTab: AlmanacTab,
    nowMinutes: Int,
    circadianConfig: CircadianConfig,
    onShiftDate: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddBlock: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val bands = remember(circadianConfig) { CircadianSleepEngine.buildSkyHorizonBands(circadianConfig) }
    val liveBand = remember(bands, nowMinutes) {
        bands.firstOrNull { nowMinutes >= it.startMinute && nowMinutes < it.endMinute } ?: bands.firstOrNull()
    }
    val parsed = remember(selectedDate) {
        runCatching { LocalDate.parse(selectedDate) }.getOrElse { LocalDate.now() }
    }
    val dayTitle = remember(parsed) {
        parsed.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
    }
    val weekdayLabel = remember(parsed, selectedDate, today) {
        val wd = parsed.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
        val todayDate = runCatching { LocalDate.parse(today) }.getOrElse { LocalDate.now() }
        when (selectedDate) {
            today -> "Today · $wd"
            todayDate.plusDays(1).toString() -> "Tomorrow · $wd"
            todayDate.minusDays(1).toString() -> "Yesterday · $wd"
            else -> wd
        }
    }

    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .clickable { onShiftDate(if (activeTab == AlmanacTab.WEEK) -7 else -1) }
                        .semantics { contentDescription = "Previous date" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(CairnIcons.ChevronLeft, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = style.displayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        maxLines = 1,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = weekdayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .clickable { onShiftDate(if (activeTab == AlmanacTab.WEEK) 7 else 1) }
                        .semantics { contentDescription = "Next date" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(CairnIcons.ChevronRight, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selectedDate != today) {
                    CairnSecondaryButton(
                        onClick = onJumpToday,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Today", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .background(style.surfaceSunken)
                        .border(1.dp, style.line, RoundedCornerShape(style.controlCorner))
                        .clickable { onOpenSettings() }
                        .semantics { contentDescription = "Planner preferences" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(CairnIcons.SlidersHorizontal, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                }
                CairnPrimaryButton(
                    onClick = onOpenAddBlock,
                    containerColor = style.ember,
                    contentColor = style.onEmber,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Living Horizon Strip
        if (bands.isNotEmpty()) {
            val start = bands.first().startMinute
            val end = max(start + 60, bands.last().endMinute)
            val span = (end - start).toFloat()
            val nowFrac = ((nowMinutes - start).toFloat() / span).coerceIn(0f, 1f)
            val isToday = selectedDate == today
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
            ) {
                var xCursor = 0f
                bands.forEach { b ->
                    val w = ((b.endMinute - b.startMinute).toFloat() / span) * size.width
                    drawRect(
                        color = skyPhaseColor(style, b.id),
                        topLeft = Offset(xCursor, 0f),
                        size = Size(max(2f, w), size.height)
                    )
                    xCursor += w
                }
                if (isToday) {
                    val nx = nowFrac * size.width
                    drawRect(
                        color = style.ember,
                        topLeft = Offset(nx - 2f, 0f),
                        size = Size(4f, size.height)
                    )
                }
            }
            liveBand?.let { b ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${b.shortLabel} · ${b.startTime}–${b.endTime}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        fontFamily = CairnMonoFamily
                    )
                    Text(
                        text = "Best for ${b.recommendedEnergy}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.emberText
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlmanacTodayTabContent(
    selectedDate: String,
    today: String,
    nowMinutes: Int,
    allTasks: List<TimeBlockTask>,
    inboxTasks: List<TimeBlockTask>,
    rhythm: AlmanacDayRhythm,
    settings: TimeBlockingSettings,
    circadianConfig: CircadianConfig,
    isLowEnergy: Boolean,
    activeTimer: ActiveTimeBlockTimerSession?,
    onToggleLowEnergy: () -> Unit,
    onStartTimer: (TimeBlockTask) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onExtendTimer: (Int) -> Unit,
    onFinishTimer: () -> Unit,
    onOpenFullTimer: () -> Unit,
    onToggleComplete: (String) -> Unit,
    onResizeBlock: (String, Int) -> Unit,
    onRescheduleBlock: (String, RescheduleTarget) -> Unit,
    onSplitBlock: (String) -> Unit,
    onSwitchVariant: (String, String) -> Unit,
    onEditBlock: (TimeBlockTask) -> Unit,
    onDeleteBlock: (TimeBlockTask) -> Unit,
    onQuickCreate: (QuickCreateBlockInput) -> Unit,
    onOpenInboxTab: () -> Unit,
    onOpenFieldbookGuide: (String, String) -> Unit,
    onOpenCheckIn: ((TimeBlockTask) -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    var expandedId by remember { mutableStateOf<String?>(null) }
    var celebrateKey by remember { mutableIntStateOf(0) }
    var stampActive by remember { mutableStateOf(false) }
    LaunchedEffect(celebrateKey) {
        if (celebrateKey > 0 && !style.reducedMotion) {
            stampActive = true
            delay(180L)
            stampActive = false
        }
    }

    val stampScale by animateFloatAsState(
        targetValue = if (stampActive && !style.reducedMotion) 1.022f else 1f,
        animationSpec = tween(durationMillis = if (style.reducedMotion) 0 else 220),
        label = "almanacStampScale"
    )

    val dayBlocks = remember(allTasks, selectedDate) {
        allTasks.filter { it.date == selectedDate && it.inTimeline && it.status != "skipped" }
            .sortedBy { it.scheduledTime }
    }
    val overlaps = remember(dayBlocks, selectedDate) {
        TimeBlockingAlmanacEngine.detectOverlaps(dayBlocks, selectedDate)
    }
    val focalBlock = remember(dayBlocks, activeTimer, selectedDate, today, nowMinutes) {
        activeTimer?.linkedBlockId?.let { id -> dayBlocks.firstOrNull { it.id == id } }
            ?: dayBlocks.firstOrNull { !it.completed }
    }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        // 1. Day Rhythm Ring Card
        CairnCard(
            modifier = Modifier.graphicsLayer {
                scaleX = stampScale
                scaleY = stampScale
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Day rhythm",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                CairnSelectChip(
                    label = if (isLowEnergy) "Calm pace on" else "Calm pace",
                    selected = isLowEnergy,
                    onClick = onToggleLowEnergy
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val cap = max(120, rhythm.capacityMinutes).toFloat()
                val plannedSweep = (rhythm.plannedMinutes / cap).coerceIn(0f, 1f) * 360f
                val focusedSweep = (rhythm.focusedMinutes / cap).coerceIn(0f, 1f) * 360f
                Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(104.dp)) {
                        val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(style.surfaceSunken, 0f, 360f, false, style = stroke)
                        drawArc(style.lineStrong, -90f, plannedSweep, false, style = stroke)
                        drawArc(
                            if (rhythm.focusedMinutes > 0) style.ember else style.ok,
                            -90f,
                            focusedSweep,
                            false,
                            style = stroke
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = TimeBlockingAlmanacEngine.formatHoursMins(rhythm.focusedMinutes),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = CairnMonoFamily,
                            color = style.text
                        )
                        Text(
                            text = "${rhythm.completedCount}/${rhythm.totalCount} done",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AlmanacStatRow("Planned", TimeBlockingAlmanacEngine.formatHoursMins(rhythm.plannedMinutes), style.text)
                    AlmanacStatRow("Open room", TimeBlockingAlmanacEngine.formatHoursMins(rhythm.openMinutes), style.text)
                    AlmanacStatRow("Energy fit", "${rhythm.circadianFitPct}%", style.emberText)
                    AlmanacStatRow("Rest held", TimeBlockingAlmanacEngine.formatHoursMins(rhythm.recoveryMinutes), style.ok)
                }
            }
            if (rhythm.workloadLevel == "heavy") {
                CairnSunkenBox(borderColor = style.warn.copy(alpha = 0.45f)) {
                    Text(
                        "Day feels full (${TimeBlockingAlmanacEngine.formatHoursMins(rhythm.plannedMinutes)}). Consider stepping one block down to Minimum scope or moving it to tomorrow.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text
                    )
                }
            }
        }

        // 2. Focus Dock Card
        CairnCard {
            if (activeTimer != null) {
                val isPaused = activeTimer.phase == "paused"
                val targetMins = (activeTimer.targetWorkSeconds / 60).coerceAtLeast(1)
                Text(
                    activeTimer.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isPaused) "Paused · tap Resume to continue" else "Focus running · ${targetMins}m target",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = { if (isPaused) onResumeTimer() else onPauseTimer() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isPaused) "Resume" else "Pause", style = MaterialTheme.typography.labelMedium)
                    }
                    CairnPrimaryButton(
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                            playGentleCue(style.soundEnabled, isComplete = true)
                            celebrateKey += 1
                            onFinishTimer()
                        },
                        containerColor = style.ember,
                        contentColor = style.onEmber,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Finish", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = { onExtendTimer(5) }, modifier = Modifier.weight(1f)) {
                        Text("+5m", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily)
                    }
                    CairnSecondaryButton(onClick = onOpenFullTimer, modifier = Modifier.weight(1f)) {
                        Text("Full timer", style = MaterialTheme.typography.labelSmall)
                    }
                }
            } else if (focalBlock != null) {
                Text(
                    "Up next",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Text(
                    focalBlock.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "${focalBlock.scheduledTime} · ${focalBlock.estimatedDurationMinutes}m · ${TimeBlockingAlmanacEngine.energyOfBlock(focalBlock)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = {
                            playGentleCue(style.soundEnabled, isComplete = false)
                            onStartTimer(focalBlock)
                        },
                        containerColor = style.ember,
                        contentColor = style.onEmber,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Start focus", style = MaterialTheme.typography.labelMedium)
                    }
                    CairnSecondaryButton(
                        onClick = {
                            haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                            playGentleCue(style.soundEnabled, isComplete = true)
                            celebrateKey += 1
                            onToggleComplete(focalBlock.id)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Done", style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                Text(
                    "All clear for today",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    "Enjoy the open breathing room or pull an idea from your Inbox.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                CairnSecondaryButton(onClick = onOpenInboxTab, modifier = Modifier.fillMaxWidth()) {
                    Text("Browse inbox (${inboxTasks.size})", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 3. Chronological Timeline (default) + optional 24h Color Grid
        var canvasFilter by rememberSaveable { mutableStateOf("all") }
        var viewMode by rememberSaveable { mutableStateOf("timeline") } // "timeline" | "cozy"
        var quickSlotTime by remember { mutableStateOf<String?>(null) }
        var quickSlotTitle by remember { mutableStateOf("") }
        var quickSlotDuration by remember { mutableIntStateOf(45) }
        var quickSlotCategory by remember { mutableStateOf("deep-work") }

        val filteredDayBlocks = remember(dayBlocks, canvasFilter) {
            if (canvasFilter == "all") dayBlocks
            else dayBlocks.filter { TimeBlockingAlmanacEngine.canonicalCategoryKey(it.category) == canvasFilter }
        }
        val laidOutBlocks = remember(filteredDayBlocks, selectedDate, viewMode) {
            if (viewMode == "cozy") TimeBlockingAlmanacEngine.layoutOverlappingBlocks(filteredDayBlocks, selectedDate)
            else emptyList()
        }

        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Day timeline",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = if (viewMode == "cozy") {
                            "${filteredDayBlocks.size} blocks · 24h color grid · Tap any square"
                        } else {
                            "${filteredDayBlocks.size} blocks · Chronological planned vs actual"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(style.controlCorner))
                        .background(style.surfaceSunken)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf("timeline" to "Timeline", "cozy" to "24h Grid").forEach { (id, label) ->
                        val active = viewMode == id
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .background(if (active) style.surface else Color.Transparent)
                                .clickable(role = Role.Tab) { viewMode = id }
                                .semantics {
                                    role = Role.Tab
                                    selected = active
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) style.text else style.text2
                            )
                        }
                    }
                }
            }

            // Category Color Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                COZY_FILTER_KEYS.forEach { (key, label) ->
                    val active = canvasFilter == key
                    val filterPal = if (key == "all") null else style.categoryPalette(TimeBlockingAlmanacEngine.canonicalCategoryKey(key))
                    val swatch = filterPal?.main ?: style.primary
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (active) style.primary else (filterPal?.soft ?: style.surfaceSunken),
                        border = BorderStroke(
                            1.dp,
                            if (active) style.primary else (filterPal?.border ?: style.line)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { canvasFilter = key }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (key != "all") {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (active) style.onPrimary else swatch)
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = if (active) style.onPrimary else style.text
                            )
                        }
                    }
                }
            }

            // Ready-to-Place Color-Coded Inbox Strip
            if (inboxTasks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Ready to place",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "All (${inboxTasks.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.emberText,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onOpenInboxTab)
                                .padding(horizontal = 8.dp, vertical = 12.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        inboxTasks.take(5).forEach { item ->
                            val pal = style.categoryPalette(TimeBlockingAlmanacEngine.canonicalCategoryKey(item.category))
                            val accent = pal.main
                            val suggestion = remember(item, allTasks, selectedDate, settings, circadianConfig, nowMinutes) {
                                TimeBlockingAlmanacEngine.suggestBestGapForTask(
                                    item,
                                    allTasks,
                                    today,
                                    settings,
                                    circadianConfig,
                                    nowMinutes
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pal.soft,
                                border = BorderStroke(1.dp, pal.border),
                                modifier = Modifier
                                    .width(208.dp)
                                    .heightIn(min = 56.dp)
                                    .clickable {
                                        haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.TextHandleMove)
                                        onRescheduleBlock(
                                            item.id,
                                            RescheduleTarget.Time(dateStr = suggestion.date, startTime = suggestion.startTime)
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(style.surface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(item.category),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.estimatedDurationMinutes}m → ${suggestion.startTime}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            color = style.text2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Inline Quick-Add Scratchpad when user taps an open hour slot
            val activeSlot = quickSlotTime
            if (activeSlot != null) {
                CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Add block at $activeSlot",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { quickSlotTime = null }
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                        )
                    }
                    OutlinedTextField(
                        value = quickSlotTitle,
                        onValueChange = { quickSlotTitle = it },
                        placeholder = { Text("Focus block title…", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15, 30, 45, 60, 90).forEach { mins ->
                            CairnSelectChip(
                                label = "${mins}m",
                                selected = quickSlotDuration == mins,
                                onClick = { quickSlotDuration = mins }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        COZY_FILTER_KEYS.drop(1).forEach { (key, label) ->
                            CairnSelectChip(
                                label = label,
                                selected = quickSlotCategory == key,
                                onClick = { quickSlotCategory = key },
                                categoryKey = key
                            )
                        }
                    }
                    CairnPrimaryButton(
                        onClick = {
                            val title = quickSlotTitle.trim()
                            if (title.isNotEmpty()) {
                                onQuickCreate(
                                    QuickCreateBlockInput(
                                        title = title,
                                        date = selectedDate,
                                        durationMinutes = quickSlotDuration,
                                        placement = QuickPlacement.SPECIFIC_TIME,
                                        startTime = activeSlot,
                                        category = quickSlotCategory,
                                        energy = if (quickSlotCategory == "deep-work" || quickSlotCategory == "learning") "high" else if (quickSlotCategory == "rest") "recovery" else "medium"
                                    )
                                )
                                quickSlotTitle = ""
                                quickSlotTime = null
                            }
                        },
                        containerColor = style.ember,
                        contentColor = style.onEmber,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Schedule at $activeSlot", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (viewMode == "cozy") {
                Square24HourDayGrid(
                    selectedDate = selectedDate,
                    isToday = selectedDate == today,
                    nowMinutes = nowMinutes,
                    laidOutBlocks = laidOutBlocks,
                    activeTimerBlockId = activeTimer?.linkedBlockId,
                    onToggleComplete = { id, wasCompleted ->
                        haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                        if (!wasCompleted) {
                            playGentleCue(style.soundEnabled, isComplete = true)
                            celebrateKey += 1
                        }
                        onToggleComplete(id)
                    },
                    onStartTimer = { blk ->
                        playGentleCue(style.soundEnabled, isComplete = false)
                        onStartTimer(blk)
                    },
                    onEditBlock = { blk -> onEditBlock(blk) },
                    onRescheduleBlock = { id, target ->
                        haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.TextHandleMove)
                        onRescheduleBlock(id, target)
                    },
                    onTapEmptySlot = { hhmm ->
                        quickSlotTime = hhmm
                        quickSlotTitle = ""
                    }
                )
            } else if (filteredDayBlocks.isEmpty()) {
                CairnEmptyState(
                    title = "An open timeline",
                    message = "No blocks scheduled for this view yet. Tap + Add above or switch to 24h Grid to place an hour.",
                    icon = CairnIcons.Clock,
                    categoryKey = "deep-work"
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredDayBlocks.forEach { blk ->
                        val isExpanded = expandedId == blk.id
                        val hasOverlap = blk.id in overlaps
                        val canonicalCat = TimeBlockingAlmanacEngine.canonicalCategoryKey(blk.category)
                        val pal = style.categoryPalette(canonicalCat)
                        val accent = pal.main
                        val startMin = DateTimeUtils.parseTimeMinutes(blk.scheduledTime.ifBlank { "09:00" })
                        val endMin = min(1439, startMin + max(15, blk.estimatedDurationMinutes))
                        val endStr = TimeBlockLifecycleEngine.formatMinutesToHHMM(endMin)
                        val isBlockActiveNow = activeTimer?.linkedBlockId == blk.id ||
                            (selectedDate == today && !blk.completed && nowMinutes in startMin until endMin)
                        val isCheckInDue = !blk.completed && blk.checkInStatus != "resolved" &&
                            (if (selectedDate == today) nowMinutes >= endMin else selectedDate < today)
                        val statusTone = when {
                            blk.completed -> CairnStatusTone.COMPLETED
                            isBlockActiveNow -> CairnStatusTone.ACTIVE
                            isCheckInDue || hasOverlap -> CairnStatusTone.WARN
                            blk.status == "paused" -> CairnStatusTone.NEUTRAL
                            else -> CairnStatusTone.PLANNED
                        }
                        val statusLabel = when {
                            blk.completed -> "Done"
                            isBlockActiveNow -> "Now"
                            isCheckInDue -> "Check-in due"
                            hasOverlap -> "Overlap"
                            blk.status == "paused" -> "Paused"
                            else -> "Planned"
                        }
                        val plannedVsActualLabel = if (blk.completed || blk.checkInStatus == "resolved") {
                            "Planned ${blk.estimatedDurationMinutes}m · Actual ${blk.actualDurationMinutes}m"
                        } else {
                            "${blk.estimatedDurationMinutes}m planned"
                        }
                        val hasNotesOrJournal = !blk.notes.isNullOrBlank() ||
                            !blk.actualNotes.isNullOrBlank() ||
                            blk.linkedEntityType == "journal"
                        val isSeriesPart = blk.parentRangeId != null || blk.orderInSeries != null

                        CairnTimelineBlockSurface(
                            categoryKey = canonicalCat,
                            isActiveNow = isBlockActiveNow || isExpanded,
                            isCompleted = blk.completed,
                            onClick = { expandedId = if (isExpanded) null else blk.id }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable {
                                            haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                                            if (!blk.completed) {
                                                playGentleCue(style.soundEnabled, isComplete = true)
                                                celebrateKey += 1
                                            }
                                            onToggleComplete(blk.id)
                                        }
                                        .semantics {
                                            contentDescription = if (blk.completed) "Reopen ${blk.title}" else "Complete ${blk.title}"
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (blk.completed) style.ok else style.surface)
                                            .border(
                                                1.dp,
                                                if (blk.completed) style.ok else pal.border,
                                                RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (blk.completed) CairnIcons.Check else categoryIcon(blk.category),
                                            contentDescription = null,
                                            tint = if (blk.completed) style.onEmber else accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = blk.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (blk.completed) style.text2 else style.text,
                                            textDecoration = if (blk.completed) TextDecoration.LineThrough else null,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (blk.hardAlarmEnabled == true) {
                                            Icon(
                                                CairnIcons.Bell,
                                                contentDescription = "Hard alarm enabled",
                                                tint = style.danger,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        if (hasNotesOrJournal) {
                                            Icon(
                                                CairnIcons.BookOpen,
                                                contentDescription = "Has notes or journal link",
                                                tint = style.text2,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${blk.scheduledTime}–$endStr · $plannedVsActualLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        CairnStatusDot(label = statusLabel, tone = statusTone)
                                        Text(
                                            text = categoryShortLabel(blk.category),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2
                                        )
                                        if (isSeriesPart) {
                                            Text(
                                                text = "Part ${blk.orderInSeries ?: 1}/${blk.seriesTotalBlocks ?: "?"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = CairnMonoFamily,
                                                color = style.emberText
                                            )
                                        }
                                    }
                                }

                                if (!blk.completed) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(style.controlCorner))
                                            .clickable {
                                                playGentleCue(style.soundEnabled, isComplete = false)
                                                onStartTimer(blk)
                                            }
                                            .semantics { contentDescription = "Start focus for ${blk.title}" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(CairnIcons.Play, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Expanded Block Control Strip (shared cleanly for both Cozy Canvas and List modes)
            val selectedBlock = expandedId?.let { id -> dayBlocks.firstOrNull { it.id == id } }
            if (selectedBlock != null) {
                val selStartMin = DateTimeUtils.parseTimeMinutes(selectedBlock.scheduledTime.ifBlank { "09:00" })
                val selPal = style.categoryPalette(TimeBlockingAlmanacEngine.canonicalCategoryKey(selectedBlock.category))
                val selAccent = selPal.main
                val fieldbookId = selectedBlock.linkedEntityId?.takeIf { selectedBlock.linkedEntityType == "fieldbook" && it.isNotBlank() }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = selPal.soft,
                    border = BorderStroke(1.dp, selPal.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedBlock.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${selectedBlock.scheduledTime} · ${selectedBlock.estimatedDurationMinutes}m · ${categoryShortLabel(selectedBlock.category)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable(role = Role.Button) { expandedId = null }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Done",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text2
                                )
                            }
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CairnSecondaryButton(
                                onClick = { onResizeBlock(selectedBlock.id, max(15, selectedBlock.estimatedDurationMinutes - 15)) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("-15m", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily) }
                            CairnSecondaryButton(
                                onClick = { onResizeBlock(selectedBlock.id, min(240, selectedBlock.estimatedDurationMinutes + 15)) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("+15m", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily) }
                            CairnSecondaryButton(
                                onClick = {
                                    val prevTime = TimeBlockLifecycleEngine.formatMinutesToHHMM(max(0, selStartMin - 30))
                                    onRescheduleBlock(selectedBlock.id, RescheduleTarget.Time(dateStr = selectedBlock.date, startTime = prevTime))
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("-30m earlier", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = {
                                    val nextTime = TimeBlockLifecycleEngine.formatMinutesToHHMM(min(1410, selStartMin + 30))
                                    onRescheduleBlock(selectedBlock.id, RescheduleTarget.Time(dateStr = selectedBlock.date, startTime = nextTime))
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("+30m later", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = {
                                    val nextDate = runCatching { LocalDate.parse(selectedBlock.date).plusDays(1).toString() }.getOrDefault(today)
                                    onRescheduleBlock(selectedBlock.id, RescheduleTarget.Time(dateStr = nextDate, startTime = selectedBlock.scheduledTime.ifBlank { "09:00" }))
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Tomorrow", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = { onSplitBlock(selectedBlock.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Split", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = {
                                    val nextVar = if (selectedBlock.activeScopeVariant == "minimum") "standard" else "minimum"
                                    onSwitchVariant(selectedBlock.id, nextVar)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text(if (selectedBlock.activeScopeVariant == "minimum") "Standard" else "Minimum", style = MaterialTheme.typography.labelSmall) }
                            if (fieldbookId != null) {
                                CairnSecondaryButton(
                                    onClick = { onOpenFieldbookGuide(fieldbookId, selectedBlock.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Step guide", style = MaterialTheme.typography.labelSmall) }
                            }
                            if (onOpenCheckIn != null) {
                                CairnPrimaryButton(
                                    onClick = { onOpenCheckIn(selectedBlock) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text(if (selectedBlock.checkInStatus == "resolved") "Edit check-in" else "Check in", style = MaterialTheme.typography.labelSmall) }
                            }
                            CairnSecondaryButton(
                                onClick = { onEditBlock(selectedBlock) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Edit", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = {
                                    expandedId = null
                                    onDeleteBlock(selectedBlock)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Delete", style = MaterialTheme.typography.labelSmall, color = style.danger) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlmanacStatRow(label: String, value: String, valueColor: Color) {
    val style = LocalSanctuaryStyle.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = style.text2)
        Text(value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, fontFamily = CairnMonoFamily, color = valueColor)
    }
}

@Composable
fun AlmanacWeekTabContent(
    selectedDate: String,
    today: String,
    allTasks: List<TimeBlockTask>,
    settings: TimeBlockingSettings,
    circadianConfig: CircadianConfig,
    onSelectDayAndOpenToday: (String) -> Unit,
    onCreateOnDate: (String) -> Unit,
    onCopyPreviousDay: (String, String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val weekDates = remember(selectedDate) { TimeBlockingAlmanacEngine.formatWeekDates(selectedDate, weekStartMonday = true) }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Week schedule", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                CairnSecondaryButton(
                    onClick = {
                        val src = runCatching { LocalDate.parse(selectedDate).minusDays(1).toString() }.getOrDefault(today)
                        onCopyPreviousDay(src, selectedDate)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy prev day", style = MaterialTheme.typography.labelSmall)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                weekDates.forEach { dt ->
                    val iso = dt.toString()
                    val isToday = iso == today
                    val rhythm = remember(allTasks, iso, settings, circadianConfig) {
                        TimeBlockingAlmanacEngine.computeDayRhythm(allTasks, iso, settings, circadianConfig)
                    }
                    val loadFrac = (rhythm.plannedMinutes.toFloat() / max(240f, rhythm.capacityMinutes * 0.65f)).coerceIn(0f, 1f)
                    val dayTasks = remember(allTasks, iso) {
                        allTasks.filter { it.date == iso && it.inTimeline && it.status != "skipped" }.sortedBy { it.scheduledTime }
                    }

                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (isToday) style.emberSoft else style.surfaceSunken,
                        border = BorderStroke(1.dp, if (isToday) style.ember else style.line),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable { onSelectDayAndOpenToday(iso) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${dt.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)} ${dt.dayOfMonth}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isToday) style.emberText else style.text
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "${TimeBlockingAlmanacEngine.formatHoursMins(rhythm.plannedMinutes)} · ${rhythm.completedCount}/${rhythm.totalCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable { onCreateOnDate(iso) }
                                            .semantics { contentDescription = "Add block on $iso" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(CairnIcons.Plus, contentDescription = null, tint = style.emberText, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(style.line)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(loadFrac)
                                        .height(4.dp)
                                        .background(if (rhythm.workloadLevel == "heavy") style.warn else style.ember)
                                )
                            }
                            if (dayTasks.isNotEmpty()) {
                                Text(
                                    text = dayTasks.take(3).joinToString("  ·  ") { "${it.scheduledTime} ${it.title}" },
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

@Composable
fun AlmanacMonthTabContent(
    selectedDate: String,
    today: String,
    allTasks: List<TimeBlockTask>,
    unplannedLogs: List<UnplannedTimeLog>,
    onSelectDate: (String) -> Unit,
    onJumpToday: (String) -> Unit,
    onJumpWeek: (String) -> Unit,
    onCreateOnDate: (String) -> Unit,
    onToggleComplete: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var showYearHeatmap by rememberSaveable { mutableStateOf(false) }
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    val monthAnchor = remember(today, monthOffset) {
        val base = runCatching { LocalDate.parse(today) }.getOrElse { LocalDate.now() }
        YearMonth.from(base).plusMonths(monthOffset.toLong()).atDay(1).toString()
    }
    val cells = remember(allTasks, monthAnchor, today, unplannedLogs) {
        TimeBlockingAlmanacEngine.buildMonthCalendarMatrix(allTasks, monthAnchor, today, unplannedLogs)
    }
    val heatmap = remember(allTasks, today, unplannedLogs) {
        TimeBlockingAlmanacEngine.buildYearHeatmap(allTasks, today, unplannedLogs, numWeeks = 26)
    }
    val dayBlocks = remember(allTasks, selectedDate) {
        allTasks.filter { it.date == selectedDate && it.inTimeline && it.status != "skipped" }.sortedBy { it.scheduledTime }
    }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        CairnCard(borderColor = style.categoryPalette("health").border) {
            CairnSubTabBar(
                items = remember {
                    listOf(
                        CairnDomainTabItem(false, "Month grid", "health", CairnIcons.Calendar),
                        CairnDomainTabItem(true, "Year heatmap", "learning", CairnIcons.Flame)
                    )
                },
                selectedValue = showYearHeatmap,
                onSelect = { showYearHeatmap = it }
            )

            if (!showYearHeatmap) {
                val monthTitle = remember(monthAnchor) {
                    val parsedAnchor = runCatching { LocalDate.parse(monthAnchor) }.getOrElse { LocalDate.now() }
                    parsedAnchor.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable { monthOffset -= 1 }
                            .semantics { contentDescription = "Previous month" },
                        contentAlignment = Alignment.Center
                    ) { Icon(CairnIcons.ChevronLeft, contentDescription = null, tint = style.text2) }
                    Text(monthTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable { monthOffset += 1 }
                            .semantics { contentDescription = "Next month" },
                        contentAlignment = Alignment.Center
                    ) { Icon(CairnIcons.ChevronRight, contentDescription = null, tint = style.text2) }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            week.forEach { cell ->
                                val isSel = cell.date == selectedDate
                                val bg = when {
                                    cell.heatLevel == 0 -> style.surfaceSunken
                                    cell.hasRestProtection && cell.focusedMinutes == 0 -> style.okSoft
                                    else -> style.heatColor(cell.heatLevel)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(style.smallCorner))
                                        .background(bg)
                                        .border(
                                            1.dp,
                                            when {
                                                isSel -> style.ember
                                                cell.isToday -> style.primary
                                                else -> style.line
                                            },
                                            RoundedCornerShape(style.smallCorner)
                                        )
                                        .clickable { onSelectDate(cell.date) }
                                        .padding(4.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.align(Alignment.Center),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = cell.dayNumber.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            fontWeight = if (cell.isToday || isSel) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (cell.inMonth) style.text else style.text3
                                        )
                                        if (cell.blockCount > 0) {
                                            Text(
                                                text = "${cell.completedCount}/${cell.blockCount}",
                                                fontSize = 10.sp,
                                                fontFamily = CairnMonoFamily,
                                                color = style.text2
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnStatPill(
                        label = "Continuity",
                        value = "${heatmap.currentContinuityStreak}d",
                        categoryKey = "joy",
                        icon = CairnIcons.Flame,
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Best",
                        value = "${heatmap.bestContinuityStreak}d",
                        categoryKey = "deep-work",
                        icon = CairnIcons.Award,
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Rest held",
                        value = "${heatmap.protectedRestDays}",
                        categoryKey = "health",
                        icon = CairnIcons.Heart,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    heatmap.weeks.forEach { col ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            col.forEach { day ->
                                val color = when {
                                    day.isFuture -> style.bg
                                    day.hasRestProtection && day.focusedMinutes == 0 -> style.okSoft
                                    else -> style.heatColor(day.heatLevel)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(color)
                                        .border(
                                            1.dp,
                                            if (day.date == selectedDate || day.isToday) style.primary else style.line,
                                            RoundedCornerShape(3.dp)
                                        )
                                        .clickable(enabled = !day.isFuture) { onSelectDate(day.date) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Agenda Panel
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(selectedDate, style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.text2)
                    Text("Day agenda", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                }
                CairnSecondaryButton(
                    onClick = { onCreateOnDate(selectedDate) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) { Text("+ Add", style = MaterialTheme.typography.labelSmall) }
            }
            if (dayBlocks.isEmpty()) {
                Text("Nothing scheduled yet on this day.", style = MaterialTheme.typography.bodySmall, color = style.text2)
            } else {
                dayBlocks.forEach { b ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onToggleComplete(b.id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (b.completed) CairnIcons.CheckCircle2 else CairnIcons.Square,
                            contentDescription = null,
                            tint = if (b.completed) style.ok else style.text3,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${b.scheduledTime}  ${b.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (b.completed) style.text2 else style.text,
                            textDecoration = if (b.completed) TextDecoration.LineThrough else null,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${b.estimatedDurationMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                CairnPrimaryButton(
                    onClick = { onJumpToday(selectedDate) },
                    modifier = Modifier.weight(1f)
                ) { Text("Open Today", style = MaterialTheme.typography.labelMedium) }
                CairnSecondaryButton(
                    onClick = { onJumpWeek(selectedDate) },
                    modifier = Modifier.weight(1f)
                ) { Text("Open Week", style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlmanacInboxTabContent(
    inboxTasks: List<TimeBlockTask>,
    allTasks: List<TimeBlockTask>,
    selectedDate: String,
    today: String,
    nowMinutes: Int,
    settings: TimeBlockingSettings,
    circadianConfig: CircadianConfig,
    onQuickAddInbox: (QuickCreateBlockInput) -> Unit,
    onScheduleTask: (String, String, String) -> Unit,
    onEditTask: (TimeBlockTask) -> Unit,
    onDeleteTask: (TimeBlockTask) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var draftTitle by rememberSaveable { mutableStateOf("") }
    var draftMins by rememberSaveable { mutableIntStateOf(30) }
    var draftCategory by rememberSaveable { mutableStateOf("work") }
    var inboxQuery by rememberSaveable { mutableStateOf("") }
    var inboxCategoryFilter by rememberSaveable { mutableStateOf("all") }

    val filteredInboxTasks = remember(inboxTasks, inboxQuery, inboxCategoryFilter) {
        val q = inboxQuery.trim().lowercase()
        inboxTasks.filter { task ->
            val catKey = TimeBlockingAlmanacEngine.canonicalCategoryKey(task.category)
            val filterMatch = inboxCategoryFilter == "all" || catKey == TimeBlockingAlmanacEngine.canonicalCategoryKey(inboxCategoryFilter)
            val queryMatch = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                (task.notes ?: "").lowercase().contains(q) ||
                task.tags.orEmpty().any { it.lowercase().contains(q) }
            filterMatch && queryMatch
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        val joyPal = style.categoryPalette("joy")
        CairnCard(borderColor = joyPal.border) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CategoryIconTile(category = "joy", size = CategoryTileSize.SM) { tint ->
                    Icon(CairnIcons.Inbox, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                }
                Text("Task capture", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
            }
            OutlinedTextField(
                value = draftTitle,
                onValueChange = { draftTitle = it },
                label = { Text("Capture a task or idea for later") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 30, 45, 60, 90).forEach { m ->
                    CairnSelectChip(
                        label = "${m}m",
                        selected = draftMins == m,
                        onClick = { draftMins = m }
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("work" to "Craft", "learning" to "Learn", "health" to "Body", "rest" to "Rest").forEach { (id, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = draftCategory == id,
                        onClick = { draftCategory = id },
                        categoryKey = id
                    )
                }
            }
            CairnPrimaryButton(
                onClick = {
                    val clean = draftTitle.trim()
                    if (clean.isNotBlank()) {
                        onQuickAddInbox(
                            QuickCreateBlockInput(
                                title = clean,
                                date = selectedDate,
                                durationMinutes = draftMins,
                                category = draftCategory,
                                placement = QuickPlacement.UNSCHEDULED
                            )
                        )
                        draftTitle = ""
                    }
                },
                containerColor = style.ember,
                contentColor = style.onEmber,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add to inbox", style = MaterialTheme.typography.labelMedium)
            }
        }

        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Waiting to schedule (${filteredInboxTasks.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                if (inboxQuery.isNotBlank() || inboxCategoryFilter != "all") {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) {
                                inboxQuery = ""
                                inboxCategoryFilter = "all"
                            }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Clear", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                    }
                }
            }
            if (inboxTasks.isNotEmpty()) {
                CairnSearchField(
                    query = inboxQuery,
                    onQueryChange = { inboxQuery = it },
                    placeholder = "Search tasks, notes, or tags…"
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all" to "All", "work" to "Craft", "learning" to "Learn", "health" to "Body", "rest" to "Rest").forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = inboxCategoryFilter == id,
                            onClick = { inboxCategoryFilter = id },
                            categoryKey = if (id == "all") "systems" else id
                        )
                    }
                }
            }
            if (filteredInboxTasks.isEmpty()) {
                CairnEmptyState(
                    title = if (inboxTasks.isEmpty()) "Inbox is clear" else "No matching tasks",
                    message = if (inboxTasks.isEmpty()) {
                        "Capture anything above anytime and slot it into your day when you are ready."
                    } else {
                        "Try clearing your search or choosing another category."
                    },
                    icon = CairnIcons.Inbox,
                    categoryKey = "joy"
                )
            } else {
                filteredInboxTasks.forEach { task ->
                    val suggestion = remember(task, allTasks, today, settings, circadianConfig, nowMinutes) {
                        TimeBlockingAlmanacEngine.suggestBestGapForTask(task, allTasks, today, settings, circadianConfig, nowMinutes)
                    }
                    val canonicalCat = TimeBlockingAlmanacEngine.canonicalCategoryKey(task.category)
                    val hasGoalLink = task.linkedEntityType != null && task.linkedEntityId != null
                    val hasNotes = !task.notes.isNullOrBlank()
                    val statusLabel = when {
                        hasGoalLink -> "Linked"
                        hasNotes -> "Notes"
                        else -> "Unscheduled"
                    }
                    val statusTone = if (hasGoalLink) CairnStatusTone.ACTIVE else CairnStatusTone.PLANNED

                    CairnTimelineBlockSurface(
                        categoryKey = canonicalCat,
                        onClick = { onEditTask(task) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryIconTile(category = canonicalCat, size = CategoryTileSize.SM) { tint ->
                                Icon(categoryIcon(task.category), contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${task.estimatedDurationMinutes}m · ${suggestion.bandLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    CairnStatusDot(label = statusLabel, tone = statusTone)
                                    task.tags.orEmpty().take(2).forEach { tag ->
                                        Text(
                                            text = "#$tag",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2
                                        )
                                    }
                                }
                            }
                            CairnSecondaryButton(
                                onClick = { onScheduleTask(task.id, suggestion.date, suggestion.startTime) },
                                isActive = true,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = (if (suggestion.isTomorrow) "Tmrw " else "") + suggestion.startTime,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { onDeleteTask(task) }
                                    .semantics { contentDescription = "Delete ${task.title}" },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(CairnIcons.Trash2, contentDescription = null, tint = style.text2, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
