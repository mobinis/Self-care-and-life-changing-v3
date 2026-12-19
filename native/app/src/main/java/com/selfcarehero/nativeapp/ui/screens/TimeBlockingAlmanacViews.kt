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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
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
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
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
import kotlin.math.roundToInt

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
    when (TimeBlockingAlmanacEngine.canonicalCategoryKey(categoryId)) {
        "health" -> style.catBody
        "systems" -> style.catMind
        "deep-work" -> style.catWork
        "learning" -> style.catLearn
        "relationships" -> style.catPeople
        else -> style.catRest
    }

private fun categoryIcon(categoryId: String): ImageVector =
    when (TimeBlockingAlmanacEngine.canonicalCategoryKey(categoryId)) {
        "deep-work" -> CairnIcons.Flame
        "health" -> CairnIcons.Activity
        "learning" -> CairnIcons.BookOpen
        "relationships" -> CairnIcons.Heart
        "rest" -> CairnIcons.Moon
        else -> CairnIcons.Compass
    }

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
    "deep-work" -> "Craft",
    "health" -> "Vitality",
    "learning" -> "Learn",
    "systems" -> "Systems",
    "relationships" -> "Care",
    "rest" -> "Rest"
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
            HorizontalDivider(color = style.line)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AlmanacTab.entries.forEach { tab ->
                    val isSelected = activeTab == tab
                    val icon = when (tab) {
                        AlmanacTab.TODAY -> CairnIcons.Clock
                        AlmanacTab.WEEK -> CairnIcons.Calendar
                        AlmanacTab.MONTH -> CairnIcons.LayoutGrid
                        AlmanacTab.INBOX -> CairnIcons.FolderInput
                        AlmanacTab.REVIEW -> CairnIcons.BarChart3
                    }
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
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable { onSelectTab(tab) }
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .padding(vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) style.emberText else style.text2,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) style.emberText else style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(2.dp)
                                .background(
                                    if (isSelected) style.ember else style.surface,
                                    RoundedCornerShape(1.dp)
                                )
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
        when (selectedDate) {
            today -> "Today · $wd"
            LocalDate.parse(today).plusDays(1).toString() -> "Tomorrow · $wd"
            LocalDate.parse(today).minusDays(1).toString() -> "Yesterday · $wd"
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
    onOpenFieldbookGuide: (String, String) -> Unit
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

        // 3. Cozy Color-Coded Drag-and-Drop Block Studio
        var canvasFilter by rememberSaveable { mutableStateOf("all") }
        var viewMode by rememberSaveable { mutableStateOf("cozy") } // "cozy" | "list"
        var quickSlotTime by remember { mutableStateOf<String?>(null) }
        var quickSlotTitle by remember { mutableStateOf("") }
        var quickSlotDuration by remember { mutableIntStateOf(45) }
        var quickSlotCategory by remember { mutableStateOf("deep-work") }

        val filteredDayBlocks = remember(dayBlocks, canvasFilter) {
            if (canvasFilter == "all") dayBlocks
            else dayBlocks.filter { TimeBlockingAlmanacEngine.canonicalCategoryKey(it.category) == canvasFilter }
        }
        val laidOutBlocks = remember(filteredDayBlocks, selectedDate) {
            TimeBlockingAlmanacEngine.layoutOverlappingBlocks(filteredDayBlocks, selectedDate)
        }

        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Day canvas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = if (viewMode == "cozy") {
                            "${filteredDayBlocks.size} blocks · Long-press a block to drag"
                        } else {
                            "${filteredDayBlocks.size} blocks · Compact list"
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
                    listOf("cozy" to "Cozy", "list" to "List").forEach { (id, label) ->
                        val active = viewMode == id
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(style.smallCorner))
                                .background(if (active) style.surface else Color.Transparent)
                                .clickable { viewMode = id }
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
                    val swatch = if (key == "all") style.primary else categoryAccentColor(style, key)
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (active) style.primary else swatch.copy(alpha = if (style.isDark) 0.16f else 0.10f),
                        border = BorderStroke(
                            1.dp,
                            if (active) style.primary else swatch.copy(alpha = if (style.isDark) 0.36f else 0.24f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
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
                                .heightIn(min = 32.dp)
                                .clickable(onClick = onOpenInboxTab)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        inboxTasks.take(5).forEach { item ->
                            val accent = categoryAccentColor(style, item.category)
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
                                color = accent.copy(alpha = if (style.isDark) 0.20f else 0.12f),
                                border = BorderStroke(1.dp, accent.copy(alpha = if (style.isDark) 0.42f else 0.30f)),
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
                                .heightIn(min = 36.dp)
                                .clickable { quickSlotTime = null }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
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
                                onClick = { quickSlotCategory = key }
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
                CozyDayBlockCanvas(
                    selectedDate = selectedDate,
                    today = today,
                    nowMinutes = nowMinutes,
                    settings = settings,
                    circadianConfig = circadianConfig,
                    laidOutBlocks = laidOutBlocks,
                    activeTimerBlockId = activeTimer?.linkedBlockId,
                    expandedId = expandedId,
                    onToggleExpand = { id -> expandedId = if (expandedId == id) null else id },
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
                    onRescheduleBlock = { id, target ->
                        haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.TextHandleMove)
                        onRescheduleBlock(id, target)
                    },
                    onResizeBlock = { id, newDur ->
                        haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.TextHandleMove)
                        onResizeBlock(id, newDur)
                    },
                    onTapEmptySlot = { hhmm ->
                        quickSlotTime = hhmm
                        quickSlotTitle = ""
                    }
                )
            } else if (filteredDayBlocks.isEmpty()) {
                CairnSunkenBox {
                    Text(
                        "No blocks scheduled in this view. Tap + Add or pick an open hour in Cozy mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredDayBlocks.forEach { blk ->
                        val isExpanded = expandedId == blk.id
                        val hasOverlap = blk.id in overlaps
                        val accent = categoryAccentColor(style, blk.category)
                        val startMin = DateTimeUtils.parseTimeMinutes(blk.scheduledTime.ifBlank { "09:00" })
                        val endStr = TimeBlockLifecycleEngine.formatMinutesToHHMM(min(1439, startMin + max(15, blk.estimatedDurationMinutes)))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (blk.completed) style.surfaceSunken else accent.copy(alpha = if (style.isDark) 0.19f else 0.11f),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isExpanded -> accent
                                    hasOverlap -> style.warn
                                    blk.completed -> style.line
                                    else -> accent.copy(alpha = if (style.isDark) 0.42f else 0.30f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .clickable { expandedId = if (isExpanded) null else blk.id }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                if (blk.completed) style.ok else accent.copy(alpha = 0.45f),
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

                                Column(modifier = Modifier.weight(1f)) {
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
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (hasOverlap) {
                                            Icon(CairnIcons.AlertTriangle, contentDescription = "Overlap warning", tint = style.warn, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text(
                                        text = "${blk.scheduledTime}–$endStr · ${blk.estimatedDurationMinutes}m · ${categoryShortLabel(blk.category)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2
                                    )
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
                val selAccent = categoryAccentColor(style, selectedBlock.category)
                val fieldbookId = selectedBlock.linkedEntityId?.takeIf { selectedBlock.linkedEntityType == "fieldbook" && it.isNotBlank() }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = selAccent.copy(alpha = if (style.isDark) 0.16f else 0.08f),
                    border = BorderStroke(1.dp, selAccent.copy(alpha = 0.45f)),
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
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text2,
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clickable { expandedId = null }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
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
private fun CozyDayBlockCanvas(
    selectedDate: String,
    today: String,
    nowMinutes: Int,
    settings: TimeBlockingSettings,
    circadianConfig: CircadianConfig,
    laidOutBlocks: List<com.selfcarehero.nativeapp.domain.AlmanacLayoutBlock>,
    activeTimerBlockId: String?,
    expandedId: String?,
    onToggleExpand: (String) -> Unit,
    onToggleComplete: (String, Boolean) -> Unit,
    onStartTimer: (TimeBlockTask) -> Unit,
    onRescheduleBlock: (String, RescheduleTarget) -> Unit,
    onResizeBlock: (String, Int) -> Unit,
    onTapEmptySlot: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val density = LocalDensity.current
    val isToday = selectedDate == today
    val hourDp = 76.dp
    val dpPerMin = hourDp / 60f
    val pxPerMin = with(density) { dpPerMin.toPx() }.coerceAtLeast(0.5f)
    val gutterDp = 50.dp

    val baseStartHour = settings.startHour.coerceIn(4, 10)
    val baseEndHour = settings.endHour.coerceIn(baseStartHour + 6, 23)
    val earliestBlockHour = laidOutBlocks.minOfOrNull { (it.startMin / 60).coerceIn(0, 10) } ?: baseStartHour
    val latestBlockHour = laidOutBlocks.maxOfOrNull { ((it.endMin + 59) / 60).coerceIn(baseStartHour + 6, 24) } ?: baseEndHour
    val startHour = min(baseStartHour, earliestBlockHour)
    val endHour = max(baseEndHour, latestBlockHour)
    val startMin = startHour * 60
    val endMin = endHour * 60
    val totalHeightDp = hourDp * (endHour - startHour)

    val bands = remember(circadianConfig) { CircadianSleepEngine.buildSkyHorizonBands(circadianConfig) }

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    var resizingId by remember { mutableStateOf<String?>(null) }
    var resizeDeltaY by remember { mutableFloatStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = style.surfaceSunken.copy(alpha = if (style.isDark) 0.72f else 0.45f),
        border = BorderStroke(1.dp, style.line),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 12.dp, end = 8.dp)
                .height(totalHeightDp)
        ) {
            val laneWidthDp = (maxWidth - gutterDp).coerceAtLeast(160.dp)

            // 1. Subtle circadian chapter wash bands
            bands.forEach { b ->
                val bandStart = max(startMin, b.startMinute)
                val bandEnd = min(endMin, b.endMinute)
                if (bandEnd > bandStart) {
                    val topDp = dpPerMin * (bandStart - startMin)
                    val bandHeightDp = dpPerMin * (bandEnd - bandStart)
                    Box(
                        modifier = Modifier
                            .offset(x = gutterDp, y = topDp)
                            .width(laneWidthDp)
                            .height(bandHeightDp)
                            .background(skyPhaseColor(style, b.id).copy(alpha = if (style.isDark) 0.16f else 0.22f))
                    )
                }
            }

            // 2. Whisper-quiet hourly gridlines, tappable empty hours, & chapter labels
            (startHour..endHour).forEach { hr ->
                val topDp = hourDp * (hr - startHour)
                val hhmm = TimeBlockLifecycleEngine.formatMinutesToHHMM(hr * 60)
                val chapter = when (hr) {
                    startHour -> if (hr < 12) "Morning" else null
                    12 -> "Afternoon"
                    18 -> "Evening"
                    else -> null
                }
                Row(
                    modifier = Modifier
                        .offset(y = topDp - 8.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = hhmm,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text3,
                        modifier = Modifier
                            .width(gutterDp)
                            .padding(end = 6.dp),
                        maxLines = 1
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (hr < endHour) hourDp else 16.dp)
                            .clickable(enabled = hr < endHour) { onTapEmptySlot(hhmm) }
                    ) {
                        HorizontalDivider(color = style.line.copy(alpha = 0.85f))
                        if (chapter != null) {
                            Text(
                                text = chapter,
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text3,
                                modifier = Modifier.padding(start = 6.dp, top = 2.dp)
                            )
                        }
                        if (hr < endHour) {
                            Spacer(modifier = Modifier.weight(1f))
                            HorizontalDivider(
                                color = style.line.copy(alpha = 0.35f),
                                thickness = 0.5.dp
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 3. Friendly Empty State Prompt
            if (laidOutBlocks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = style.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, style.line),
                    modifier = Modifier
                        .offset(x = gutterDp + 16.dp, y = 92.dp)
                        .width((laneWidthDp - 32.dp).coerceAtLeast(120.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Open canvas ready",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "Tap any hour to sketch a cozy block or tap a tile in Ready to place.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }

            // 4. Live Now Time Beacon
            if (isToday && nowMinutes in startMin..endMin) {
                val nowTopDp = dpPerMin * (nowMinutes - startMin)
                Row(
                    modifier = Modifier
                        .offset(y = nowTopDp - 10.dp)
                        .fillMaxWidth()
                        .zIndex(15f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = style.ember
                    ) {
                        Text(
                            text = TimeBlockLifecycleEngine.formatMinutesToHHMM(nowMinutes),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = style.onEmber,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(style.ember)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(style.ember)
                    )
                }
            }

            // 5. Color-Coded Cozy Blocks with Side-by-Side Overlap Packing & Drag-and-Drop
            laidOutBlocks.forEach { laid ->
                val blk = laid.task
                val accent = categoryAccentColor(style, blk.category)
                val isDragging = draggingId == blk.id
                val isResizing = resizingId == blk.id
                val isExpanded = expandedId == blk.id
                val isActive = activeTimerBlockId == blk.id

                val originStart = laid.startMin
                val originDur = laid.durationMin

                val previewStart = if (isDragging) {
                    TimeBlockingAlmanacEngine.snapMinutesTo15(
                        originStart + (dragDeltaY / pxPerMin).roundToInt(),
                        minMinutes = startMin,
                        maxMinutes = max(startMin, endMin - originDur)
                    )
                } else {
                    originStart
                }
                val previewDur = if (isResizing) {
                    TimeBlockingAlmanacEngine.snapDurationTo15(
                        originDur + (resizeDeltaY / pxPerMin).roundToInt(),
                        minMinutes = 15,
                        maxMinutes = min(240, max(15, endMin - originStart))
                    )
                } else {
                    originDur
                }

                val topDp = dpPerMin * (previewStart - startMin)
                val heightDp = maxOf(44.dp, dpPerMin * previewDur - 3.dp)
                val colGapDp = 4.dp
                val colWidthDp = (laneWidthDp - colGapDp * (laid.totalColumns - 1)) / laid.totalColumns
                val colXDp = gutterDp + (colWidthDp + colGapDp) * laid.columnIndex
                val startStr = TimeBlockLifecycleEngine.formatMinutesToHHMM(previewStart)
                val endStr = TimeBlockLifecycleEngine.formatMinutesToHHMM(min(1439, previewStart + previewDur))

                val fillColor = when {
                    blk.completed -> style.surfaceSunken
                    else -> accent.copy(alpha = if (style.isDark) 0.23f else 0.14f)
                }
                val borderColor = when {
                    isDragging || isResizing || isActive || isExpanded -> accent
                    laid.hasOverlap -> style.warn
                    blk.completed -> style.line
                    else -> accent.copy(alpha = if (style.isDark) 0.48f else 0.34f)
                }

                // Origin dashed placeholder while dragging vertically
                if (isDragging && previewStart != originStart) {
                    Box(
                        modifier = Modifier
                            .offset(x = colXDp, y = dpPerMin * (originStart - startMin))
                            .width(colWidthDp)
                            .height(maxOf(44.dp, dpPerMin * originDur - 3.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, style.lineStrong, RoundedCornerShape(14.dp))
                            .background(style.surfaceSunken.copy(alpha = 0.35f))
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = fillColor,
                    border = BorderStroke(if (isDragging || isActive || isExpanded) 1.5.dp else 1.dp, borderColor),
                    shadowElevation = if (isDragging || isResizing) 6.dp else 0.dp,
                    modifier = Modifier
                        .offset(x = colXDp, y = topDp)
                        .width(colWidthDp)
                        .height(heightDp)
                        .zIndex(if (isDragging || isResizing) 20f else if (isExpanded) 12f else if (isActive) 10f else 4f)
                        .graphicsLayer {
                            if (isDragging) {
                                scaleX = 1.025f
                                scaleY = 1.025f
                            }
                        }
                        .pointerInput(blk.id, originStart, originDur, pxPerMin, startMin, endMin) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingId = blk.id
                                    dragDeltaY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragDeltaY += dragAmount.y
                                },
                                onDragEnd = {
                                    val committedStart = TimeBlockingAlmanacEngine.snapMinutesTo15(
                                        originStart + (dragDeltaY / pxPerMin).roundToInt(),
                                        minMinutes = startMin,
                                        maxMinutes = max(startMin, endMin - originDur)
                                    )
                                    draggingId = null
                                    dragDeltaY = 0f
                                    if (committedStart != originStart) {
                                        onRescheduleBlock(
                                            blk.id,
                                            RescheduleTarget.Time(
                                                dateStr = blk.date,
                                                startTime = TimeBlockLifecycleEngine.formatMinutesToHHMM(committedStart)
                                            )
                                        )
                                    }
                                },
                                onDragCancel = {
                                    draggingId = null
                                    dragDeltaY = 0f
                                }
                            )
                        }
                        .clickable { onToggleExpand(blk.id) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(start = 6.dp, end = 4.dp, top = 4.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Tactile Category Icon / Complete Checkbox
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleComplete(blk.id, blk.completed) }
                                    .semantics {
                                        contentDescription = if (blk.completed) "Reopen ${blk.title}" else "Complete ${blk.title}"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (blk.completed) style.ok else style.surface)
                                        .border(1.dp, if (blk.completed) style.ok else accent.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (blk.completed) CairnIcons.Check else categoryIcon(blk.category),
                                        contentDescription = null,
                                        tint = if (blk.completed) style.onEmber else accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f).padding(top = 2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = blk.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (blk.completed) style.text2 else style.text,
                                        textDecoration = if (blk.completed) TextDecoration.LineThrough else null,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (laid.hasOverlap) {
                                        Icon(
                                            imageVector = CairnIcons.AlertTriangle,
                                            contentDescription = "Overlapping block",
                                            tint = style.warn,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "$startStr–$endStr · ${previewDur}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = if (isDragging || isResizing) accent else style.text2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!blk.completed && laid.totalColumns == 1) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (isActive) accent else style.surface.copy(alpha = 0.8f))
                                        .clickable { onStartTimer(blk) }
                                        .semantics { contentDescription = "Start focus for ${blk.title}" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CairnIcons.Play,
                                        contentDescription = null,
                                        tint = if (isActive) style.onEmber else accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        // Subtle tactile bottom drag handle for live 15m duration resizing
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .pointerInput(blk.id, originStart, originDur, pxPerMin) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            resizingId = blk.id
                                            resizeDeltaY = 0f
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            resizeDeltaY += dragAmount
                                        },
                                        onDragEnd = {
                                            val committedDur = TimeBlockingAlmanacEngine.snapDurationTo15(
                                                originDur + (resizeDeltaY / pxPerMin).roundToInt(),
                                                minMinutes = 15,
                                                maxMinutes = min(240, max(15, endMin - originStart))
                                            )
                                            resizingId = null
                                            resizeDeltaY = 0f
                                            if (committedDur != originDur) {
                                                onResizeBlock(blk.id, committedDur)
                                            }
                                        },
                                        onDragCancel = {
                                            resizingId = null
                                            resizeDeltaY = 0f
                                        }
                                    )
                                }
                                .semantics { contentDescription = "Drag to resize ${blk.title}" },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(accent.copy(alpha = if (isResizing) 0.85f else 0.32f))
                            )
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
        YearMonth.from(LocalDate.parse(today)).plusMonths(monthOffset.toLong()).atDay(1).toString()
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
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnSelectChip(
                    label = "Month grid",
                    selected = !showYearHeatmap,
                    onClick = { showYearHeatmap = false },
                    modifier = Modifier.weight(1f)
                )
                CairnSelectChip(
                    label = "Year heatmap",
                    selected = showYearHeatmap,
                    onClick = { showYearHeatmap = true },
                    modifier = Modifier.weight(1f)
                )
            }

            if (!showYearHeatmap) {
                val monthTitle = remember(monthAnchor) {
                    LocalDate.parse(monthAnchor).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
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
                                                fontSize = 9.sp,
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
                    CairnSunkenBox(modifier = Modifier.weight(1f)) {
                        Text("Continuity", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        Text("${heatmap.currentContinuityStreak}d", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, fontFamily = CairnMonoFamily, color = style.text)
                    }
                    CairnSunkenBox(modifier = Modifier.weight(1f)) {
                        Text("Best", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        Text("${heatmap.bestContinuityStreak}d", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, fontFamily = CairnMonoFamily, color = style.text)
                    }
                    CairnSunkenBox(modifier = Modifier.weight(1f)) {
                        Text("Rest held", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        Text("${heatmap.protectedRestDays}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, fontFamily = CairnMonoFamily, color = style.ok)
                    }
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

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        CairnCard {
            Text("Inbox capture", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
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
                        onClick = { draftCategory = id }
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
            Text("Waiting to schedule (${inboxTasks.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
            if (inboxTasks.isEmpty()) {
                Text("Inbox is clear. Capture anything above anytime.", style = MaterialTheme.typography.bodySmall, color = style.text2)
            } else {
                inboxTasks.forEach { task ->
                    val suggestion = remember(task, allTasks, today, settings, circadianConfig, nowMinutes) {
                        TimeBlockingAlmanacEngine.suggestBestGapForTask(task, allTasks, today, settings, circadianConfig, nowMinutes)
                    }
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.surfaceSunken,
                        border = BorderStroke(1.dp, style.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onEditTask(task) }
                            ) {
                                Text(task.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${task.estimatedDurationMinutes}m · ${suggestion.bandLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            CairnSecondaryButton(
                                onClick = { onScheduleTask(task.id, suggestion.date, suggestion.startTime) },
                                isActive = true,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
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
