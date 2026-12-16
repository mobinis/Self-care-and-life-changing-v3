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
    val collapsedPeriods = remember(projection.selectedDate) { mutableStateMapOf<String, Boolean>() }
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

    val skyBands = remember(circadianConfig) {
        CircadianSleepEngine.buildSkyHorizonBands(circadianConfig)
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

    val entriesByBandId = remember(projection.timeline.timelineEntries, skyBands) {
        val grouped = skyBands.associate { it.id to mutableListOf<TimelineAgendaEntry>() }
        val fallbackNight = grouped["night"] ?: grouped.values.lastOrNull()
        val firstDawn = skyBands.firstOrNull()
        projection.timeline.timelineEntries.forEach { entry ->
            val startMin = entry.derived.startMinute
            val matchedBand = skyBands.firstOrNull { band ->
                startMin in band.startMinute until band.endMinute
            } ?: if (firstDawn != null && startMin < firstDawn.startMinute) firstDawn else null
            val targetList = matchedBand?.let { grouped[it.id] } ?: fallbackNight
            targetList?.add(entry)
        }
        grouped
    }

    val containerModifier = if (ambientGradientEnabled) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.controlCorner))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        style.skyDawn.copy(alpha = 0.28f),
                        style.skyPeak.copy(alpha = 0.22f),
                        style.skyDip.copy(alpha = 0.18f),
                        style.skyDusk.copy(alpha = 0.22f),
                        style.skyNight.copy(alpha = 0.28f)
                    )
                )
            )
            .padding(2.dp)
    } else {
        Modifier.fillMaxWidth()
    }

    SanctuarySectionCard(
        title = "SKY HORIZON · ${DateTimeUtils.getDayLabel(projection.selectedDate).uppercase()}",
        actionLabel = "+ Add Block",
        onAction = onOpenCreateNew
    ) {
        Column(modifier = containerModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(style.ember.copy(alpha = pulseAlpha))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Now ${DateTimeUtils.formatMinutesToTime(projection.currentMinuteInDay)} · ${circadianStatus.label}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = projection.activeCountdownLabel ?: "Open horizon",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    CairnTagBadge(
                        text = "Fit $computedFitPct%",
                        isEmber = computedFitPct >= 75
                    )
                }
            }

            val totalBufferMins = projection.timeline.timelineEntries.sumOf { (it.block.bufferMinutes ?: 0).coerceAtLeast(0) }
            val protectedCount = projection.timeline.timelineEntries.count { it.block.isBuffer == true || it.block.isProtectedRecovery == true }
            CairnSunkenBox(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Icon(CairnIcons.Shield, contentDescription = null, tint = style.ok, modifier = Modifier.size(15.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Buffer Cushion",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "Protected transitions absorb slip without pushing later blocks.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }
                    CairnTagBadge(
                        text = "${totalBufferMins}m · ${protectedCount} protected",
                        tint = style.ok,
                        background = style.okSoft,
                        border = style.ok.copy(alpha = 0.35f)
                    )
                }
            }

            if (circadianConfig.enabled) {
                skyBands.forEach { band ->
                    val bandBg = when (band.id) {
                        "dawn" -> style.skyDawn
                        "peak" -> style.skyPeak
                        "flow" -> style.skyFlow
                        "dip" -> style.skyDip
                        "dusk" -> style.skyDusk
                        else -> style.skyNight
                    }
                    val bandEntries = entriesByBandId[band.id].orEmpty()
                    val chapterMins = bandEntries.sumOf { it.derived.durationMinutes }
                    val isCurrentBand = projection.timeline.isToday &&
                        (projection.currentMinuteInDay in band.startMinute until band.endMinute ||
                            (band.id == "night" && (projection.currentMinuteInDay >= band.startMinute || projection.currentMinuteInDay < skyBands.first().startMinute)))
                    val isCollapsed = collapsedPeriods[band.id] ?: (bandEntries.isEmpty() && !isCurrentBand)

                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.surface,
                        border = BorderStroke(
                            width = if (isCurrentBand) 1.5.dp else 1.dp,
                            color = if (isCurrentBand) style.ember else style.line
                        ),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            bandBg.copy(alpha = if (ambientGradientEnabled) 0.55f else 0.25f),
                                            style.surface.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(style.smallCorner))
                                    .clickable { collapsedPeriods[band.id] = !isCollapsed }
                                    .semantics { heading() },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${band.shortLabel} · ${band.startTime}–${band.endTime}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = CairnMonoFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isCurrentBand) style.emberText else style.text
                                        )
                                        if (isCurrentBand) {
                                            CairnTagBadge(text = "LIVE", isEmber = true)
                                        }
                                    }
                                    Text(
                                        text = if (bandEntries.isNotEmpty()) {
                                            "${band.label} · ${bandEntries.size} block(s) · ${chapterMins}m"
                                        } else {
                                            band.scienceCue
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CairnSecondaryButton(
                                        onClick = { onCreateAtSlot(band.startTime) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("+ Slot", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Icon(
                                        if (isCollapsed) CairnIcons.ChevronDown else CairnIcons.ChevronUp,
                                        contentDescription = if (isCollapsed) "Expand ${band.label}" else "Collapse ${band.label}",
                                        tint = style.text2,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            if (isCurrentBand) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(style.ember.copy(alpha = pulseAlpha))
                                    )
                                    Text(
                                        text = "NOW ${DateTimeUtils.formatMinutesToTime(projection.currentMinuteInDay)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = style.emberText
                                    )
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = style.ember.copy(alpha = 0.55f),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (!isCollapsed) {
                                if (bandEntries.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(style.smallCorner),
                                        color = style.surface.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, style.line),
                                        tonalElevation = 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { onCreateAtSlot(band.startTime) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Open ${band.shortLabel.lowercase()} horizon (${band.recommendedEnergy} energy)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.text2
                                            )
                                            Text(
                                                text = "+ Place at ${band.startTime}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                                fontWeight = FontWeight.SemiBold,
                                                color = style.emberText
                                            )
                                        }
                                    }
                                } else {
                                    bandEntries.forEachIndexed { idx, entry ->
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
                                                    Text(
                                                        text = "${entry.gapStartTime} · ${entry.gapBeforeMinutes}m open space",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                                        color = style.text2
                                                    )
                                                    Text(
                                                        text = "+ Fill",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = style.emberText
                                                    )
                                                }
                                            }
                                        }

                                        val nextEntry = bandEntries.getOrNull(idx + 1)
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
                }
            } else if (projection.timeline.timelineEntries.isEmpty()) {
                Text(
                    text = "Your horizon is open on ${DateTimeUtils.getDayLabel(projection.selectedDate)}. Schedule a timed block or place a flexible window.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                CairnPrimaryButton(
                    onClick = onOpenCreateNew,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Block or Flexible Window", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                projection.timeline.timelinePeriods.forEach { periodGroup ->
                    val isCollapsed = collapsedPeriods[periodGroup.key.name] == true
                    val chapterMins = periodGroup.entries.sumOf { it.derived.durationMinutes }

                    CairnSunkenBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable { collapsedPeriods[periodGroup.key.name] = !isCollapsed }
                            .semantics { heading() }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${periodGroup.label} · ${periodGroup.entries.size} block(s) · ${chapterMins}m",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Icon(
                                if (isCollapsed) CairnIcons.ChevronDown else CairnIcons.ChevronUp,
                                contentDescription = if (isCollapsed) "Expand ${periodGroup.label}" else "Collapse ${periodGroup.label}",
                                tint = style.text2,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (!isCollapsed) {
                        periodGroup.entries.forEachIndexed { idx, entry ->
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
                                        Text(
                                            text = "${entry.gapStartTime} · ${entry.gapBeforeMinutes}m open space",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                            color = style.text2
                                        )
                                        Text(
                                            text = "+ Fill",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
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
