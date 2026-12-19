package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.domain.AlmanacLayoutBlock
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAlmanacEngine
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CategoryColorSet
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.performIfEnabled
import kotlin.math.max
import kotlin.math.min

private data class DayChapterDef(
    val id: String,
    val title: String,
    val rangeLabel: String,
    val hours: List<Int>
)

private val DAY_CHAPTERS = listOf(
    DayChapterDef("night", "Night", "12a–5a", (0..5).toList()),
    DayChapterDef("morning", "Morning", "6a–11a", (6..11).toList()),
    DayChapterDef("afternoon", "Afternoon", "12p–5p", (12..17).toList()),
    DayChapterDef("evening", "Evening", "6p–11p", (18..23).toList())
)

private val LEGEND_CATEGORY_KEYS = listOf(
    "deep-work",
    "learning",
    "health",
    "relationships",
    "joy",
    "rest",
    "systems"
)

private fun formatCompactHourLabel(hour: Int): String = when {
    hour == 0 -> "12a"
    hour < 12 -> "${hour}a"
    hour == 12 -> "12p"
    else -> "${hour - 12}p"
}

private fun formatHourHHMM(hour: Int): String = "${hour.coerceIn(0, 23).toString().padStart(2, '0')}:00"

/**
 * Compact, tactile 24-hour square block grid (4 columns x 6 rows across 4 calm day chapters).
 * Replaces long vertical pixel-per-hour scrolling with a color-coded, at-a-glance human view
 * where every hour is a rounded square box and tapping an occupied square opens a clean detail sheet.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun Square24HourDayGrid(
    selectedDate: String,
    isToday: Boolean,
    nowMinutes: Int,
    laidOutBlocks: List<AlmanacLayoutBlock>,
    activeTimerBlockId: String?,
    onToggleComplete: (blockId: String, wasCompleted: Boolean) -> Unit,
    onStartTimer: (TimeBlockTask) -> Unit,
    onEditBlock: (TimeBlockTask) -> Unit,
    onRescheduleBlock: (blockId: String, target: RescheduleTarget) -> Unit,
    onTapEmptySlot: (hhmm: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val nowHour = (nowMinutes / 60).coerceIn(0, 23)
    var inspectedHour by remember { mutableStateOf<Int?>(null) }

    val blocksByHour = remember(laidOutBlocks) {
        val map = mutableMapOf<Int, MutableList<AlmanacLayoutBlock>>()
        for (hour in 0..23) {
            val hStart = hour * 60
            val hEnd = (hour + 1) * 60
            val hits = laidOutBlocks.filter { laid ->
                val effectiveEnd = max(laid.startMin + 1, laid.endMin)
                laid.startMin < hEnd && effectiveEnd > hStart
            }.sortedBy { it.startMin }
            if (hits.isNotEmpty()) {
                map[hour] = hits.toMutableList()
            }
        }
        map
    }

    val occupiedHourCount = blocksByHour.size
    val openHourCount = 24 - occupiedHourCount
    val totalPlannedMins = remember(laidOutBlocks) {
        laidOutBlocks.sumOf { max(15, it.durationMin) }
    }
    val categoryMix = remember(laidOutBlocks) {
        laidOutBlocks
            .groupBy { TimeBlockingAlmanacEngine.canonicalCategoryKey(it.task.category) }
            .mapValues { (_, list) -> list.sumOf { max(15, it.durationMin) } }
            .entries
            .sortedByDescending { it.value }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Day summary bar + proportional pastel category ribbon
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(style.controlCorner + 2.dp),
            color = style.surfaceSunken,
            border = BorderStroke(1.dp, style.line),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$occupiedHourCount filled · $openHourCount open",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "${TimeBlockingAlmanacEngine.formatHoursMins(totalPlannedMins)} planned",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                }

                // Soft color ribbon showing the day's category proportions
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(style.line.copy(alpha = 0.55f))
                ) {
                    if (categoryMix.isNotEmpty() && totalPlannedMins > 0) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            categoryMix.forEach { (catKey, mins) ->
                                val pal = style.categoryPalette(catKey)
                                Box(
                                    modifier = Modifier
                                        .weight(mins.toFloat())
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(pal.main.copy(alpha = 0.85f))
                                )
                            }
                        }
                    }
                }

                // Compact color key so hues are always decoded with plain text
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LEGEND_CATEGORY_KEYS.forEach { key ->
                        val pal = style.categoryPalette(key)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(pal.main)
                            )
                            Text(
                                text = pal.shortLabel,
                                fontSize = 10.sp,
                                color = style.text2
                            )
                        }
                    }
                }
            }
        }

        // 4 day chapters × 6 square boxes each (4-column rows, 3+3 or 4+2 balanced rows)
        // To keep the 24 hours super cute, balanced, and easy to scan in clean 4-column rows:
        // Group strictly as 6 clean rows of 4 square boxes with chapter headers at 00, 06, 12, 18.
        val rowsByChapter = listOf(
            DAY_CHAPTERS[0] to style.skyNight,
            DAY_CHAPTERS[1] to style.skyDawn,
            DAY_CHAPTERS[2] to style.skyPeak,
            DAY_CHAPTERS[3] to style.skyDusk
        )

        rowsByChapter.forEach { (chapter, skyTint) ->
            val chapterFilledCount = chapter.hours.count { blocksByHour.containsKey(it) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp)
                        .semantics { heading() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(skyTint.copy(alpha = 0.85f))
                                .border(0.5.dp, style.lineStrong, RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = "${chapter.title} · ${chapter.rangeLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    if (chapterFilledCount > 0) {
                        Text(
                            text = "$chapterFilledCount active",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                    }
                }

                // Cute 3-column × 2-row square grid per 6-hour chapter = 24 balanced square boxes!
                chapter.hours.chunked(3).forEach { rowHours ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowHours.forEach { hour ->
                            val hits = blocksByHour[hour].orEmpty()
                            val isCurrentHour = isToday && nowHour == hour
                            HourSquareTile(
                                hour = hour,
                                chapterSkyTint = skyTint,
                                blocksInHour = hits,
                                isCurrentHour = isCurrentHour,
                                activeTimerBlockId = activeTimerBlockId,
                                onClick = {
                                    haptic.performIfEnabled(style.hapticsEnabled)
                                    if (hits.isEmpty()) {
                                        onTapEmptySlot(formatHourHHMM(hour))
                                    } else {
                                        inspectedHour = hour
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Hour Detail Bottom Sheet when tapping an occupied hour square
    inspectedHour?.let { targetHour ->
        val hourBlocks = blocksByHour[targetHour].orEmpty()
        HourDetailBottomSheet(
            hour = targetHour,
            selectedDate = selectedDate,
            isCurrentHour = isToday && nowHour == targetHour,
            blocks = hourBlocks,
            activeTimerBlockId = activeTimerBlockId,
            onDismiss = { inspectedHour = null },
            onToggleComplete = { id, wasDone ->
                haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                onToggleComplete(id, wasDone)
            },
            onStartTimer = { blk ->
                inspectedHour = null
                onStartTimer(blk)
            },
            onEditBlock = { blk ->
                inspectedHour = null
                onEditBlock(blk)
            },
            onMovePlusOneHour = { blk ->
                val curStart = DateTimeUtils.parseTimeMinutes(blk.scheduledTime.ifBlank { formatHourHHMM(targetHour) })
                val nextStart = min(23 * 60 + 30, curStart + 60)
                haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.TextHandleMove)
                onRescheduleBlock(
                    blk.id,
                    RescheduleTarget.Time(
                        dateStr = selectedDate,
                        startTime = TimeBlockLifecycleEngine.formatMinutesToHHMM(nextStart)
                    )
                )
            },
            onAddAtHour = {
                inspectedHour = null
                onTapEmptySlot(formatHourHHMM(targetHour))
            }
        )
    }
}

@Composable
private fun HourSquareTile(
    hour: Int,
    chapterSkyTint: Color,
    blocksInHour: List<AlmanacLayoutBlock>,
    isCurrentHour: Boolean,
    activeTimerBlockId: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val primaryEntry = blocksInHour.firstOrNull()
    val primaryBlock = primaryEntry?.task
    val isEmpty = primaryBlock == null
    val allDone = blocksInHour.isNotEmpty() && blocksInHour.all { it.task.completed || it.task.outcome == "completed" }
    val hasActiveTimer = blocksInHour.any { it.task.id == activeTimerBlockId }
    val hasHardAlarm = blocksInHour.any { it.task.hardAlarmEnabled == true }

    val primaryPalette: CategoryColorSet? = primaryBlock?.let {
        style.categoryPalette(TimeBlockingAlmanacEngine.canonicalCategoryKey(it.category))
    }

    val tileBg = when {
        primaryBlock == null || primaryPalette == null -> chapterSkyTint.copy(alpha = if (style.isDark) 0.24f else 0.42f)
        allDone -> style.surfaceSunken
        else -> primaryPalette.soft
    }
    val tileBorder = when {
        hasActiveTimer -> style.ember
        isCurrentHour -> style.ember
        primaryBlock == null || primaryPalette == null -> style.line
        allDone -> style.ok.copy(alpha = 0.45f)
        else -> primaryPalette.border
    }
    val borderWidth = if (isCurrentHour || hasActiveTimer) 2.dp else 1.dp

    val tileShape = RoundedCornerShape(14.dp)
    val labelText = formatCompactHourLabel(hour)
    val a11ySummary = when {
        primaryBlock == null -> "$labelText, open hour. Tap to schedule a block."
        blocksInHour.size == 1 -> "$labelText, ${primaryBlock.title}, ${primaryBlock.estimatedDurationMinutes} minutes${if (allDone) ", completed" else ""}${if (isCurrentHour) ", current hour" else ""}."
        else -> "$labelText, ${blocksInHour.size} blocks starting with ${primaryBlock.title}${if (isCurrentHour) ", current hour" else ""}."
    }

    Surface(
        modifier = modifier
            .aspectRatio(1.02f)
            .clip(tileShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = a11ySummary
            },
        shape = tileShape,
        color = tileBg,
        border = BorderStroke(borderWidth, tileBorder),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top row: hour stamp + Now badge OR cute category icon chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = labelText,
                    fontSize = 11.sp,
                    fontFamily = CairnMonoFamily,
                    fontWeight = if (isCurrentHour || !isEmpty) FontWeight.SemiBold else FontWeight.Medium,
                    color = when {
                        isCurrentHour -> style.emberText
                        primaryBlock == null || primaryPalette == null -> style.text2
                        allDone -> style.text2
                        else -> primaryPalette.ink
                    },
                    maxLines = 1
                )

                when {
                    isCurrentHour -> {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = style.ember,
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                text = "Now",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = style.onEmber,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    primaryBlock != null && primaryPalette != null -> {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (allDone) style.ok else style.surface.copy(alpha = 0.85f)
                                )
                                .border(
                                    0.5.dp,
                                    if (allDone) style.ok else primaryPalette.border,
                                    RoundedCornerShape(6.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (allDone) CairnIcons.Check else categoryIconVector(primaryBlock.category),
                                contentDescription = null,
                                tint = if (allDone) style.onEmber else primaryPalette.main,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    else -> {
                        Icon(
                            imageVector = CairnIcons.Plus,
                            contentDescription = null,
                            tint = style.text3.copy(alpha = 0.7f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // Middle: readable task title for occupied squares, serene open cue for empty
            if (primaryBlock != null && primaryPalette != null) {
                Text(
                    text = primaryBlock.title,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (allDone) style.text2 else primaryPalette.ink,
                    textDecoration = if (allDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Box(modifier = Modifier.fillMaxWidth())
            }

            // Bottom: duration + hard alarm cue + multi-block color dots
            if (primaryBlock != null && primaryPalette != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (hasHardAlarm) {
                            Icon(
                                imageVector = CairnIcons.Bell,
                                contentDescription = "Hard alarm enabled",
                                tint = if (allDone) style.text2 else primaryPalette.main,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Text(
                            text = if (blocksInHour.size > 1) {
                                "${blocksInHour.size} blocks"
                            } else {
                                "${primaryBlock.estimatedDurationMinutes}m"
                            },
                            fontSize = 10.sp,
                            fontFamily = CairnMonoFamily,
                            color = if (allDone) style.text2 else primaryPalette.ink.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }

                    if (blocksInHour.size > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            blocksInHour.take(3).forEach { entry ->
                                val pal = style.categoryPalette(TimeBlockingAlmanacEngine.canonicalCategoryKey(entry.task.category))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(pal.main)
                                )
                            }
                        }
                    } else if (hasActiveTimer) {
                        Icon(
                            imageVector = CairnIcons.Play,
                            contentDescription = "Active focus timer",
                            tint = style.emberText,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = if (hour in 0..5) "Rest" else "Open",
                    fontSize = 10.sp,
                    color = style.text3,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HourDetailBottomSheet(
    hour: Int,
    selectedDate: String,
    isCurrentHour: Boolean,
    blocks: List<AlmanacLayoutBlock>,
    activeTimerBlockId: String?,
    onDismiss: () -> Unit,
    onToggleComplete: (String, Boolean) -> Unit,
    onStartTimer: (TimeBlockTask) -> Unit,
    onEditBlock: (TimeBlockTask) -> Unit,
    onMovePlusOneHour: (TimeBlockTask) -> Unit,
    onAddAtHour: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val startLabel = formatHourHHMM(hour)
    val endLabel = formatHourHHMM((hour + 1) % 24)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = style.surface,
        contentColor = style.text,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(style.lineStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$startLabel – $endLabel${if (isCurrentHour) " · Now" else ""}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "$selectedDate · ${blocks.size} ${if (blocks.size == 1) "block" else "blocks"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .semantics { contentDescription = "Close hour details" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CairnIcons.X,
                        contentDescription = null,
                        tint = style.text2,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = style.line)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                blocks.forEach { entry ->
                    val blk = entry.task
                    val isDone = blk.completed || blk.outcome == "completed"
                    val isActive = blk.id == activeTimerBlockId
                    val pal = style.categoryPalette(TimeBlockingAlmanacEngine.canonicalCategoryKey(blk.category))
                    val blockEnd = TimeBlockLifecycleEngine.formatMinutesToHHMM(min(1439, entry.endMin))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDone) style.surfaceSunken else pal.soft,
                        border = BorderStroke(1.dp, if (isActive) style.ember else if (isDone) style.line else pal.border),
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isDone) style.ok else style.surface)
                                        .border(1.dp, if (isDone) style.ok else pal.border, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isDone) CairnIcons.Check else categoryIconVector(blk.category),
                                        contentDescription = null,
                                        tint = if (isDone) style.onEmber else pal.main,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = blk.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDone) style.text2 else pal.ink,
                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${blk.scheduledTime.ifBlank { startLabel }}–$blockEnd · ${blk.estimatedDurationMinutes}m · ${pal.shortLabel}${if (blk.hardAlarmEnabled == true) " · Hard alarm" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isDone) style.text2 else pal.ink.copy(alpha = 0.8f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CairnSecondaryButton(
                                    onClick = { onToggleComplete(blk.id, isDone) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isDone) "Reopen" else "Done", style = MaterialTheme.typography.labelMedium)
                                }
                                if (!isDone) {
                                    CairnPrimaryButton(
                                        onClick = { onStartTimer(blk) },
                                        containerColor = style.ember,
                                        contentColor = style.onEmber,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isActive) "Open" else "Focus", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CairnSecondaryButton(
                                    onClick = { onEditBlock(blk) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(CairnIcons.Edit3, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit", style = MaterialTheme.typography.labelMedium)
                                }
                                if (hour < 23) {
                                    CairnSecondaryButton(
                                        onClick = { onMovePlusOneHour(blk) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(CairnIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Move +1h", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CairnPrimaryButton(
                onClick = onAddAtHour,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add block at $startLabel", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
