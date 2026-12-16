package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.CircadianSleepEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.TimelineAgendaEntry
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSegmentBar
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Composable
fun WaveDialCanvasSwitcher(
    selectedCanvas: String,
    onSelectCanvas: (String) -> Unit
) {
    CairnSegmentBar(
        items = listOf(
            "wave" to "Wave Horizon",
            "dial" to "Radial Dial",
            "grid" to "Grid"
        ),
        selectedValue = selectedCanvas,
        onSelect = onSelectCanvas
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnergyWaveHorizonTimeline(
    projection: TimeBlockLifecycleEngine.WaveDialDayProjection,
    categoryMap: Map<String, CategoryTag>,
    ambientGradientEnabled: Boolean,
    onStartBlock: (String) -> Unit,
    onPauseBlock: (String) -> Unit,
    onResumeBlock: (String) -> Unit,
    onStartFocus: (TimeBlockTask) -> Unit,
    onEditBlock: (TimeBlockTask) -> Unit,
    onCreateAtSlot: (String) -> Unit,
    onOpenCreateNew: () -> Unit,
    onResizeBlock: (blockId: String, newDurationMinutes: Int) -> Unit,
    onDuplicateBlock: (blockId: String) -> Unit,
    onCombineAdjacent: (firstId: String, secondId: String) -> Unit,
    onSwitchVariant: (blockId: String, variant: String) -> Unit,
    onSplitBlock: (blockId: String) -> Unit = {},
    circadianConfig: CircadianConfig = CircadianConfig(),
    circadianFitPct: Int? = null
) {
    val style = LocalSanctuaryStyle.current
    val pulseTransition = rememberInfiniteTransition(label = "waveNowPulse")
    val pulseAlpha by if (style.reducedMotion) {
        remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    } else {
        pulseTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
            label = "nowDotAlpha"
        )
    }

    val circadianStatus = remember(projection.currentMinuteInDay, circadianConfig) {
        CircadianSleepEngine.evaluateCircadianStatus(projection.currentMinuteInDay, circadianConfig)
    }
    val computedFitPct = remember(projection.timeline.timelineEntries, circadianConfig, circadianFitPct) {
        circadianFitPct ?: CircadianSleepEngine.computeCircadianFitPercent(
            projection.timeline.timelineEntries.map { it.block },
            circadianConfig
        )
    }

    var selectedPeriodFilter by remember(projection.selectedDate) { mutableStateOf<String>("all") }

    val totalBufferMins = remember(projection.timeline.timelineEntries) {
        projection.timeline.timelineEntries.sumOf { (it.block.bufferMinutes ?: 0).coerceAtLeast(0) }
    }
    val protectedCount = remember(projection.timeline.timelineEntries) {
        projection.timeline.timelineEntries.count { it.block.isBuffer == true || it.block.isProtectedRecovery == true }
    }

    val firstFreeSlot = remember(projection.timeline.timelineEntries) {
        projection.timeline.timelineEntries.firstOrNull { it.gapBeforeMinutes >= 15 && it.gapStartTime != null }?.gapStartTime
            ?: "09:00"
    }

    SanctuarySectionCard(
        title = "HORIZON PLAN · ${DateTimeUtils.getDayLabel(projection.selectedDate).uppercase()}",
        actionLabel = "+ Add Block",
        onAction = onOpenCreateNew
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Option B: Restrained Morning–Afternoon–Evening Horizon Indicator (Secondary Visual Anchor)
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Context Status Row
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
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(style.ember.copy(alpha = pulseAlpha))
                            )
                            Text(
                                text = "Now ${DateTimeUtils.formatMinutesToTime(projection.currentMinuteInDay)} · ${circadianStatus.label}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CairnTagBadge(
                                text = "Fit $computedFitPct%",
                                isEmber = computedFitPct >= 75
                            )
                            if (totalBufferMins > 0) {
                                CairnTagBadge(
                                    text = "${totalBufferMins}m buffer",
                                    tint = style.ok,
                                    background = style.okSoft,
                                    border = style.ok.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }

                    // Continuous 24h Horizon Gradient Bar with Scheduled Density
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        style.skyNight.copy(alpha = 0.5f),
                                        style.skyDawn.copy(alpha = 0.7f),
                                        style.skyPeak.copy(alpha = 0.6f),
                                        style.skyFlow.copy(alpha = 0.6f),
                                        style.skyDip.copy(alpha = 0.5f),
                                        style.skyDusk.copy(alpha = 0.6f),
                                        style.skyNight.copy(alpha = 0.5f)
                                    )
                                )
                            )
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height

                            // Draw period boundary tick marks at 06:00 (360m), 12:00 (720m), 18:00 (1080m)
                            listOf(360f, 720f, 1080f).forEach { min ->
                                val x = (min / 1440f) * w
                                drawLine(
                                    color = style.line.copy(alpha = 0.5f),
                                    start = Offset(x, 0f),
                                    end = Offset(x, h),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            // Draw scheduled block segments
                            projection.timeline.timelineEntries.forEach { entry ->
                                val blockStart = entry.derived.startMinute.coerceIn(0, 1440)
                                val blockEnd = entry.derived.endMinute.coerceIn(0, 1440)
                                val x1 = (blockStart / 1440f) * w
                                val x2 = (blockEnd / 1440f) * w
                                val blockW = max(2f, x2 - x1)
                                val catColor = parseHexColorOrNull(categoryMap[entry.block.category]?.hexColor) ?: style.primary
                                drawRect(
                                    color = catColor.copy(alpha = 0.85f),
                                    topLeft = Offset(x1, 4.dp.toPx()),
                                    size = Size(blockW, h - 8.dp.toPx())
                                )
                            }

                            // Draw live NOW needle if viewing today
                            if (projection.timeline.isToday) {
                                val nowX = (projection.currentMinuteInDay.coerceIn(0, 1440) / 1440f) * w
                                drawLine(
                                    color = style.ember,
                                    start = Offset(nowX, 0f),
                                    end = Offset(nowX, h),
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                        }
                    }

                    // Restrained Period Chapter Filter Buttons (Morning, Afternoon, Evening, All)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val morningEntries = projection.timeline.timelinePeriods.firstOrNull { it.key == com.selfcarehero.nativeapp.domain.DayPeriodKey.MORNING }?.entries.orEmpty()
                        val afternoonEntries = projection.timeline.timelinePeriods.firstOrNull { it.key == com.selfcarehero.nativeapp.domain.DayPeriodKey.AFTERNOON }?.entries.orEmpty()
                        val eveningEntries = projection.timeline.timelinePeriods.firstOrNull { it.key == com.selfcarehero.nativeapp.domain.DayPeriodKey.EVENING }?.entries.orEmpty()

                        listOf(
                            Triple("all", "All", projection.timeline.timelineEntries.size),
                            Triple("morning", "Morning", morningEntries.size),
                            Triple("afternoon", "Afternoon", afternoonEntries.size),
                            Triple("evening", "Evening", eveningEntries.size)
                        ).forEach { (key, lbl, cnt) ->
                            val isSelected = selectedPeriodFilter == key
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = if (isSelected) style.ember.copy(alpha = 0.18f) else style.surface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) style.ember else style.line
                                ),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { selectedPeriodFilter = key }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) style.emberText else style.text,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "$cnt",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily, fontSize = 10.sp),
                                        color = if (isSelected) style.emberText else style.text2
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Primary Scrollable Agenda
            val displayedPeriods = remember(projection.timeline.timelinePeriods, selectedPeriodFilter) {
                when (selectedPeriodFilter) {
                    "morning" -> projection.timeline.timelinePeriods.filter { it.key == com.selfcarehero.nativeapp.domain.DayPeriodKey.MORNING }
                    "afternoon" -> projection.timeline.timelinePeriods.filter { it.key == com.selfcarehero.nativeapp.domain.DayPeriodKey.AFTERNOON }
                    "evening" -> projection.timeline.timelinePeriods.filter { it.key == com.selfcarehero.nativeapp.domain.DayPeriodKey.EVENING }
                    else -> projection.timeline.timelinePeriods
                }
            }

            if (projection.timeline.timelineEntries.isEmpty()) {
                CairnSunkenBox {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Your horizon is completely clear on ${DateTimeUtils.getDayLabel(projection.selectedDate)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        CairnPrimaryButton(
                            onClick = onOpenCreateNew,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Schedule First Block", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
                displayedPeriods.forEach { periodGroup ->
                    val periodMins = periodGroup.entries.sumOf { it.derived.durationMinutes }
                    val defaultPeriodSlot = when (periodGroup.key) {
                        com.selfcarehero.nativeapp.domain.DayPeriodKey.MORNING -> "09:00"
                        com.selfcarehero.nativeapp.domain.DayPeriodKey.AFTERNOON -> "14:00"
                        com.selfcarehero.nativeapp.domain.DayPeriodKey.EVENING -> "19:00"
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Period Chapter Header
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${periodGroup.label.uppercase()} · ${periodGroup.entries.size} (${formatMinsShort(periodMins)})",
                                style = CairnSectionKicker,
                                color = style.emberText,
                                modifier = Modifier.semantics { heading() }
                            )
                            CairnSecondaryButton(
                                onClick = { onCreateAtSlot(defaultPeriodSlot) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("+ Slot", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (periodGroup.entries.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = style.surface.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, style.line),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onCreateAtSlot(defaultPeriodSlot) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Open horizon for ${periodGroup.label.lowercase()} · No blocks scheduled",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2
                                    )
                                    Text(
                                        text = "+ Place at $defaultPeriodSlot",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.emberText
                                    )
                                }
                            }
                        } else {
                            periodGroup.entries.forEachIndexed { idx, entry ->
                                // Buffer cushion / Open gap slot
                                if (entry.gapBeforeMinutes >= 15 && entry.gapStartTime != null) {
                                    Surface(
                                        shape = RoundedCornerShape(style.smallCorner),
                                        color = style.surface,
                                        border = BorderStroke(1.dp, style.line),
                                        tonalElevation = 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { onCreateAtSlot(entry.gapStartTime) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    CairnIcons.Shield,
                                                    contentDescription = null,
                                                    tint = style.ok,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "${entry.gapStartTime} · ${entry.gapBeforeMinutes}m buffer cushion / open space",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                                    color = style.text2
                                                )
                                            }
                                            Text(
                                                text = "+ Fill Slot",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = style.emberText
                                            )
                                        }
                                    }
                                }

                                val nextEntry = periodGroup.entries.getOrNull(idx + 1)
                                WaveBlockCard(
                                    entry = entry,
                                    category = categoryMap[entry.block.category],
                                    nextEntry = nextEntry,
                                    onStartBlock = { onStartBlock(entry.block.id) },
                                    onPauseBlock = { onPauseBlock(entry.block.id) },
                                    onResumeBlock = { onResumeBlock(entry.block.id) },
                                    onStartFocus = { onStartFocus(entry.block) },
                                    onEditBlock = { onEditBlock(entry.block) },
                                    onResizeBlock = { delta ->
                                        val nextDur = (entry.derived.durationMinutes + delta).coerceIn(5, 480)
                                        onResizeBlock(entry.block.id, nextDur)
                                    },
                                    onDuplicateBlock = { onDuplicateBlock(entry.block.id) },
                                    onCombineWithNext = nextEntry?.let { nxt -> { onCombineAdjacent(entry.block.id, nxt.block.id) } },
                                    onSwitchVariant = { variant -> onSwitchVariant(entry.block.id, variant) },
                                    onSplitBlock = { onSplitBlock(entry.block.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions & Day Balance Footer
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnSecondaryButton(
                    onClick = { onCreateAtSlot(firstFreeSlot) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Clock, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Find Open Time", style = MaterialTheme.typography.labelSmall)
                }
                CairnPrimaryButton(
                    onClick = onOpenCreateNew,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Block", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

private fun formatMinsShort(mins: Int): String {
    val h = mins / 60
    val m = mins % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WaveBlockCard(
    entry: TimelineAgendaEntry,
    category: CategoryTag?,
    nextEntry: TimelineAgendaEntry?,
    onStartBlock: () -> Unit,
    onPauseBlock: () -> Unit,
    onResumeBlock: () -> Unit,
    onStartFocus: () -> Unit,
    onEditBlock: () -> Unit,
    onResizeBlock: (deltaMinutes: Int) -> Unit,
    onDuplicateBlock: () -> Unit,
    onCombineWithNext: (() -> Unit)?,
    onSwitchVariant: (String) -> Unit,
    onSplitBlock: () -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val block = entry.block
    val derived = entry.derived
    val catColor = parseHexColorOrNull(category?.hexColor) ?: style.primary
    val isFlex = block.isFlexible == true
    val isRecoveryProtected = block.isProtectedRecovery == true || block.category == "recovery"
    val bufferMeaningLabel = TimeBlockLifecycleEngine.formatBufferMeaningLabel(block)
    val showBufferBadge = (block.bufferMinutes ?: 0) > 0 || block.isBuffer == true || block.isProtectedRecovery == true
    val borderCol = when {
        derived.canonicalState == CanonicalBlockState.ACTIVE -> style.ember
        derived.canonicalState == CanonicalBlockState.MISSED -> style.warn
        isRecoveryProtected -> style.ok
        else -> style.line
    }
    val cardSummaryTalkBack = buildString {
        append(TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(block))
        append(", ")
        append(derived.timeRangeLabel)
        append(", ")
        append(derived.durationMinutes)
        append(" minutes, ")
        append(derived.stateLabel)
        if (isFlex) append(", Flexible window")
        if (showBufferBadge) append(", ").append(bufferMeaningLabel)
    }

    CairnCard(
        borderColor = borderCol,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription = cardSummaryTalkBack
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(width = 4.dp, height = 16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(catColor)
                    )
                    CanonicalStatePill(derived = derived)
                }
                if (isFlex) {
                    CairnTagBadge(text = "Flexible")
                }
                if (isRecoveryProtected) {
                    CairnTagBadge(
                        text = "Protected",
                        tint = style.ok,
                        background = style.okSoft,
                        border = style.ok.copy(alpha = 0.35f)
                    )
                }
                if (showBufferBadge && !isRecoveryProtected) {
                    CairnTagBadge(
                        text = if ((block.bufferMinutes ?: 0) > 0) "+${block.bufferMinutes}m $bufferMeaningLabel" else bufferMeaningLabel
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${derived.timeRangeLabel} · ${derived.durationMinutes}m",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.Medium,
                    color = style.text2
                )
                if (block.hardAlarmEnabled == true) {
                    Icon(CairnIcons.Bell, contentDescription = "Hard alarm enabled", tint = style.danger, modifier = Modifier.size(14.dp))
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
                text = TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(block),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
        }

        val meta = buildList {
            add(category?.name ?: block.category)
            if ((block.bufferMinutes ?: 0) > 0) add("+${block.bufferMinutes}m $bufferMeaningLabel")
            else if (block.isBuffer == true || block.isProtectedRecovery == true) add(bufferMeaningLabel)
            if (!block.origin.isNullOrBlank() && block.origin != "scheduled") add(block.origin)
            if (block.actualDurationMinutes > 0 && block.actualDurationMinutes != block.estimatedDurationMinutes) {
                add("actual ${block.actualDurationMinutes}m / plan ${block.estimatedDurationMinutes}m")
            }
        }
        Text(
            text = meta.joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = style.text2
        )

        if (!block.minimumTitle.isNullOrBlank() || block.minimumDurationMinutes != null || !block.stretchTitle.isNullOrBlank() || block.stretchDurationMinutes != null) {
            val activeVar = block.activeScopeVariant ?: "standard"
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("minimum" to "Min", "standard" to "Standard", "stretch" to "Stretch").forEach { (key, lbl) ->
                    CairnSelectChip(
                        label = lbl,
                        selected = activeVar == key,
                        onClick = { onSwitchVariant(key) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                derived.isPaused -> CairnPrimaryButton(
                    onClick = onResumeBlock,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Resume", style = MaterialTheme.typography.labelSmall)
                }
                derived.canonicalState == CanonicalBlockState.ACTIVE -> CairnSecondaryButton(
                    onClick = onPauseBlock,
                    isActive = true,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(CairnIcons.Pause, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pause", style = MaterialTheme.typography.labelSmall)
                }
                else -> CairnPrimaryButton(
                    onClick = onStartBlock,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Start", style = MaterialTheme.typography.labelSmall)
                }
            }
            CairnSecondaryButton(
                onClick = onStartFocus,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(CairnIcons.Timer, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Timer", style = MaterialTheme.typography.labelSmall)
            }
            CairnSecondaryButton(
                onClick = { onResizeBlock(-15) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("-15m", style = MaterialTheme.typography.labelSmall) }
            CairnSecondaryButton(
                onClick = { onResizeBlock(15) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("+15m", style = MaterialTheme.typography.labelSmall) }
            CairnSecondaryButton(
                onClick = onDuplicateBlock,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("Dup", style = MaterialTheme.typography.labelSmall)
            }
            if (derived.durationMinutes >= 10) {
                CairnSecondaryButton(
                    onClick = onSplitBlock,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("Split", style = MaterialTheme.typography.labelSmall) }
            }
            if (onCombineWithNext != null && nextEntry != null) {
                CairnSecondaryButton(
                    onClick = onCombineWithNext,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("Combine next", style = MaterialTheme.typography.labelSmall) }
            }
            CairnSecondaryButton(
                onClick = onEditBlock,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("Edit", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
fun RadialDialFocusArcSection(
    projection: TimeBlockLifecycleEngine.WaveDialDayProjection,
    activeTimer: ActiveTimeBlockTimerSession?,
    categoryMap: Map<String, CategoryTag>,
    onStartFocusForFocal: () -> Unit,
    onOpenCreateNew: () -> Unit,
    onEditBlockById: (String) -> Unit,
    onResizeBlockById: (blockId: String, newDurationMinutes: Int) -> Unit,
    onStartBlockById: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val blockLookup = remember(projection.timeline.timelineEntries) {
        projection.timeline.timelineEntries.associateBy { it.block.id }
    }
    val ringTrackColor = style.surfaceSunken
    val tickColor = style.lineStrong
    val fallbackPrimary = style.primary
    val warnColor = style.warn
    val passColor = style.ok
    val emberColor = style.ember
    val handPath = remember { Path() }

    var nowEpochMs by remember(activeTimer?.sessionId) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeTimer?.sessionId, activeTimer?.phase) {
        nowEpochMs = System.currentTimeMillis()
        if (activeTimer != null && activeTimer.phase != "ended") {
            while (true) {
                delay(1000L)
                nowEpochMs = System.currentTimeMillis()
            }
        }
    }

    val timerSnapshot = remember(activeTimer, nowEpochMs) {
        activeTimer?.takeIf { it.phase != "ended" }?.let {
            TimeBlockTimerEngine.computeSnapshot(it, nowEpochMs)
        }
    }

    val dialSummaryDescription = remember(projection.dialSlices.size, projection.currentMinuteInDay, projection.activeCountdownLabel) {
        "24-hour focus dial at ${DateTimeUtils.formatMinutesToTime(projection.currentMinuteInDay)} showing ${projection.dialSlices.size} scheduled arc slices. ${projection.activeCountdownLabel ?: "Day is open"}"
    }

    SanctuarySectionCard(
        title = "24H RADIAL DIAL & FOCUS ARC",
        actionLabel = "+ Add Block",
        onAction = onOpenCreateNew
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(264.dp)
                    .semantics {
                        contentDescription = dialSummaryDescription
                    }
            ) {
                val strokeWidth = 26f
                val inset = strokeWidth / 2f + 12f
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = arcSize.width / 2f

                drawArc(
                    color = ringTrackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                for (quarterIdx in 0 until 96) {
                    val isHour = quarterIdx % 4 == 0
                    val isMajor = quarterIdx % 24 == 0
                    val deg = -90.0 + (quarterIdx / 96.0) * 360.0
                    val rad = deg * (PI / 180.0)
                    val innerR = radius + strokeWidth / 2f + 3f
                    val outerR = innerR + when {
                        isMajor -> 10f
                        isHour -> 6f
                        else -> 3f
                    }
                    drawLine(
                        color = if (isMajor) fallbackPrimary else tickColor,
                        start = Offset(
                            x = center.x + (cos(rad) * innerR).toFloat(),
                            y = center.y + (sin(rad) * innerR).toFloat()
                        ),
                        end = Offset(
                            x = center.x + (cos(rad) * outerR).toFloat(),
                            y = center.y + (sin(rad) * outerR).toFloat()
                        ),
                        strokeWidth = if (isMajor) 2.5f else 1.2f
                    )
                }

                projection.dialSlices.forEach { slice ->
                    val baseColor = when {
                        slice.displayStateKey == "missed" || slice.displayStateKey == "paused" -> warnColor
                        slice.isProtectedRecovery -> passColor
                        else -> parseHexColorOrNull(slice.categoryColorHex) ?: fallbackPrimary
                    }
                    val finalColor = if (slice.isFlexible) baseColor.copy(alpha = 0.55f) else baseColor
                    drawArc(
                        color = finalColor,
                        startAngle = slice.startAngleDeg,
                        sweepAngle = max(4f, slice.sweepAngleDeg - 1.2f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                val nowDeg = -90.0 + (projection.currentMinuteInDay / 1440.0) * 360.0
                val nowRad = nowDeg * (PI / 180.0)
                val handStart = radius - strokeWidth * 0.72f
                val handEnd = radius + strokeWidth * 0.72f
                handPath.reset()
                handPath.moveTo(
                    center.x + (cos(nowRad) * handStart).toFloat(),
                    center.y + (sin(nowRad) * handStart).toFloat()
                )
                handPath.lineTo(
                    center.x + (cos(nowRad) * handEnd).toFloat(),
                    center.y + (sin(nowRad) * handEnd).toFloat()
                )
                drawPath(
                    path = handPath,
                    color = emberColor,
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.width(172.dp)
            ) {
                Text(
                    text = DateTimeUtils.formatMinutesToTime(projection.currentMinuteInDay),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
                Text(
                    text = timerSnapshot?.let { "${it.phaseLabel} · ${it.formattedRemaining}" }
                        ?: projection.timeline.focalBlock?.block?.title
                        ?: "Open Horizon",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = style.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                CairnPrimaryButton(
                    onClick = onStartFocusForFocal,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(CairnIcons.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (timerSnapshot != null) "Open Timer" else "Start Focus", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("00:00 Midnight", "06:00 Morning", "12:00 Noon", "18:00 Evening").forEach { marker ->
                Text(marker, fontSize = 10.sp, color = style.text2, fontFamily = CairnMonoFamily)
            }
        }

        HorizontalDivider(thickness = 1.dp, color = style.line)

        Text(
            text = "DIAL ARCS & ACCESSIBLE SCHEDULE LIST (${projection.dialSlices.size})",
            style = CairnSectionKicker,
            color = style.text2,
            modifier = Modifier.semantics { heading() }
        )

        if (projection.dialSlices.isEmpty()) {
            Text(
                text = "No timed arcs yet. Add a block or flexible window above.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
        } else {
            projection.dialSlices.forEach { slice ->
                val catColor = parseHexColorOrNull(slice.categoryColorHex) ?: style.primary
                val entry = blockLookup[slice.blockId]
                val durationMins = entry?.derived?.durationMinutes ?: max(5, slice.endMinuteInDay - slice.startMinuteInDay)
                CairnSunkenBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = slice.accessibleDescription }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(catColor))
                            Text(
                                text = slice.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${slice.timeRangeLabel} · ${slice.stateLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2
                        )
                    }
                    if (!slice.isMidnightContinuation) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CairnSecondaryButton(
                                onClick = { onStartBlockById(slice.blockId) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("Start", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = { onResizeBlockById(slice.blockId, max(5, durationMins - 15)) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("-15m", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = { onResizeBlockById(slice.blockId, durationMins + 15) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("+15m", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = { onEditBlockById(slice.blockId) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("Edit", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        }
    }
}
