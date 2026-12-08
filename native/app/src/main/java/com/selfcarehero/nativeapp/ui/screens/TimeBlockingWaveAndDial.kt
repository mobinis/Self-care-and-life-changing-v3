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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.TimelineAgendaEntry
import com.selfcarehero.nativeapp.ui.theme.CairnEmberLight
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.CairnTimeAlertRed
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightEmberSoft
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
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "wave" to "Wave Horizon",
                "dial" to "Radial Dial",
                "grid" to "Grid (Secondary)"
            ).forEach { (id, label) ->
                val isSelected = selectedCanvas == id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectCanvas(id) }
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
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
    onSwitchVariant: (blockId: String, variant: String) -> Unit
) {
    val reducedMotion = LocalSanctuaryStyle.current.reducedMotion
    val collapsedPeriods = remember(projection.selectedDate) { mutableStateMapOf<String, Boolean>() }
    val pulseTransition = rememberInfiniteTransition(label = "waveNowPulse")
    val pulseAlpha by if (reducedMotion) {
        remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    } else {
        pulseTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
            label = "nowDotAlpha"
        )
    }

    val containerModifier = if (ambientGradientEnabled) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InkEmberLightEmberSoft.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                )
            )
    } else {
        Modifier.fillMaxWidth()
    }

    SanctuarySectionCard(
        title = "HORIZON WAVE · ${DateTimeUtils.getDayLabel(projection.selectedDate).uppercase()}",
        actionLabel = "+ Add Block",
        onAction = onOpenCreateNew
    ) {
        Column(modifier = containerModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Coral Current-Time Marker & Countdown Row (always readable with or without gradient)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, CairnEmberLight.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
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
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(CairnEmberLight.copy(alpha = pulseAlpha))
                        )
                        Text(
                            text = "Now ${DateTimeUtils.formatMinutesToTime(projection.currentMinuteInDay)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CairnEmberLight
                        )
                    }
                    Text(
                        text = projection.activeCountdownLabel ?: "Open horizon",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (projection.timeline.timelineEntries.isEmpty()) {
                Text(
                    text = "Your horizon is open on ${DateTimeUtils.getDayLabel(projection.selectedDate)}. Schedule a timed block or place a flexible window.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onOpenCreateNew,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Block or Flexible Window")
                }
            } else {
                projection.timeline.timelinePeriods.forEach { periodGroup ->
                    val isCollapsed = collapsedPeriods[periodGroup.key.name] == true
                    val chapterMins = periodGroup.entries.sumOf { it.derived.durationMinutes }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { collapsedPeriods[periodGroup.key.name] = !isCollapsed }
                            .semantics { heading() }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${periodGroup.label} · ${periodGroup.entries.size} block(s) · ${chapterMins}m",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                contentDescription = if (isCollapsed) "Expand ${periodGroup.label}" else "Collapse ${periodGroup.label}",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (!isCollapsed) {
                        periodGroup.entries.forEachIndexed { idx, entry ->
                            if (entry.gapBeforeMinutes >= 15 && entry.gapStartTime != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { onCreateAtSlot(entry.gapStartTime) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${entry.gapStartTime} · ${entry.gapBeforeMinutes}m open space",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "+ Fill",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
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
                                onSwitchVariant = { variant -> onSwitchVariant(entry.block.id, variant) }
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
    onSwitchVariant: (String) -> Unit
) {
    val block = entry.block
    val derived = entry.derived
    val catColor = parseHexColorOrNull(category?.hexColor) ?: MaterialTheme.colorScheme.primary
    val isFlex = block.isFlexible == true
    val isRecoveryProtected = block.isProtectedRecovery == true || block.category == "recovery"
    val bufferMeaningLabel = TimeBlockLifecycleEngine.formatBufferMeaningLabel(block)
    val showBufferBadge = (block.bufferMinutes ?: 0) > 0 || block.isBuffer == true || block.isProtectedRecovery == true
    val borderCol = when {
        derived.canonicalState == CanonicalBlockState.ACTIVE -> MaterialTheme.colorScheme.primary
        derived.canonicalState == CanonicalBlockState.MISSED -> CairnStatusWarn
        isRecoveryProtected -> CairnStatusPass
        else -> MaterialTheme.colorScheme.outlineVariant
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

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (derived.canonicalState == CanonicalBlockState.ACTIVE) 1.5.dp else 1.dp, borderCol)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = cardSummaryTalkBack
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(width = 4.dp, height = 18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(catColor)
                    )
                    CanonicalStatePill(derived = derived)
                    if (isFlex) {
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                text = "Flexible",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isRecoveryProtected) {
                        Surface(shape = RoundedCornerShape(6.dp), color = CairnStatusPass.copy(alpha = 0.16f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = CairnStatusPass, modifier = Modifier.size(11.dp))
                                Text("Protected", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CairnStatusPass)
                            }
                        }
                    }
                    if (showBufferBadge && !isRecoveryProtected) {
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                text = if ((block.bufferMinutes ?: 0) > 0) "+${block.bufferMinutes}m $bufferMeaningLabel" else bufferMeaningLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${derived.timeRangeLabel} · ${derived.durationMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (block.hardAlarmEnabled == true) {
                        Icon(Icons.Default.Alarm, contentDescription = "Hard alarm enabled", tint = CairnTimeAlertRed, modifier = Modifier.size(15.dp))
                    }
                }
            }

            Text(
                text = "${category?.icon ?: "📌"} ${TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(block)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )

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
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Scope variant switcher if min / standard / stretch configured
            if (!block.minimumTitle.isNullOrBlank() || block.minimumDurationMinutes != null || !block.stretchTitle.isNullOrBlank() || block.stretchDurationMinutes != null) {
                val activeVar = block.activeScopeVariant ?: "standard"
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("minimum" to "Min", "standard" to "Standard", "stretch" to "Stretch").forEach { (key, lbl) ->
                        FilterChip(
                            selected = activeVar == key,
                            onClick = { onSwitchVariant(key) },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when {
                    derived.isPaused -> Button(
                        onClick = onResumeBlock,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Resume", fontSize = 11.sp)
                    }
                    derived.canonicalState == CanonicalBlockState.ACTIVE -> OutlinedButton(
                        onClick = onPauseBlock,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pause", fontSize = 11.sp)
                    }
                    else -> Button(
                        onClick = onStartBlock,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Start", fontSize = 11.sp)
                    }
                }
                OutlinedButton(
                    onClick = onStartFocus,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Timer", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { onResizeBlock(-15) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("-15m", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = { onResizeBlock(15) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("+15m", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = onDuplicateBlock,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Dup", fontSize = 11.sp)
                }
                if (onCombineWithNext != null && nextEntry != null) {
                    OutlinedButton(
                        onClick = onCombineWithNext,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Combine next", fontSize = 11.sp) }
                }
                OutlinedButton(
                    onClick = onEditBlock,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("Edit", fontSize = 11.sp) }
            }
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
    val blockLookup = remember(projection.timeline.timelineEntries) {
        projection.timeline.timelineEntries.associateBy { it.block.id }
    }
    val ringTrackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.outline
    val fallbackPrimary = MaterialTheme.colorScheme.primary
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
        // Dial ring + center focal controls
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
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

                // Outer calm open space ring
                drawArc(
                    color = ringTrackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Subtle hour + quarter-hour ticks around outer perimeter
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

                // Authoritative block arcs (supports midnight crossing splits & flexible alpha)
                projection.dialSlices.forEach { slice ->
                    val baseColor = when {
                        slice.displayStateKey == "missed" || slice.displayStateKey == "paused" -> CairnStatusWarn
                        slice.isProtectedRecovery -> CairnStatusPass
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

                // Coral current-time hand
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
                    color = CairnEmberLight,
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }

            // Center Dial Focal Summary & CTA
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.width(172.dp)
            ) {
                Text(
                    text = DateTimeUtils.formatMinutesToTime(projection.currentMinuteInDay),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CairnEmberLight
                )
                Text(
                    text = timerSnapshot?.let { "${it.phaseLabel} · ${it.formattedRemaining}" }
                        ?: projection.timeline.focalBlock?.block?.title
                        ?: "Open Horizon",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Button(
                    onClick = onStartFocusForFocal,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (timerSnapshot != null) "Open Timer" else "Start Focus", fontSize = 11.sp)
                }
            }
        }

        // 24h Dial orientation labels
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("00:00 Midnight", "06:00 Morning", "12:00 Noon", "18:00 Evening").forEach { marker ->
                Text(marker, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        HorizontalDivider()

        // Mandatory accessible block list fallback synced 1:1 with the Dial projection
        Text(
            text = "DIAL ARCS & ACCESSIBLE SCHEDULE LIST (${projection.dialSlices.size})",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )

        if (projection.dialSlices.isEmpty()) {
            Text(
                text = "No timed arcs yet. Add a block or flexible window above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            projection.dialSlices.forEach { slice ->
                val catColor = parseHexColorOrNull(slice.categoryColorHex) ?: MaterialTheme.colorScheme.primary
                val entry = blockLookup[slice.blockId]
                val durationMins = entry?.derived?.durationMinutes ?: max(5, slice.endMinuteInDay - slice.startMinuteInDay)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = slice.accessibleDescription }
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${slice.timeRangeLabel} · ${slice.stateLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!slice.isMidnightContinuation) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onStartBlockById(slice.blockId) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Start", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = { onResizeBlockById(slice.blockId, max(5, durationMins - 15)) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("-15m", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = { onResizeBlockById(slice.blockId, durationMins + 15) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("+15m", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = { onEditBlockById(slice.blockId) },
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
