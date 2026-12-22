package com.selfcarehero.nativeapp.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CairnStone
import com.selfcarehero.nativeapp.domain.CareCorrelationInsight
import com.selfcarehero.nativeapp.domain.CognitiveTrap
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DaySeason
import com.selfcarehero.nativeapp.domain.RelationshipContact
import com.selfcarehero.nativeapp.domain.SanctuaryDepthEngine
import com.selfcarehero.nativeapp.domain.SdtNourishmentPulse
import com.selfcarehero.nativeapp.domain.StrengthProofItem
import com.selfcarehero.nativeapp.domain.ThoughtReframeDraft
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive hand-drawn Living Cairn Stone Stack card:
 * Every real act completed today (practice, focus block, reflection, kindness, check-in)
 * places an organic river stone on mossy ground with gentle tap wobble, sunlit ambient motes,
 * and a golden glow when kindness or self-compassion is present.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LivingCairnStackCard(
    appState: AppState,
    todayIso: String = DateTimeUtils.todayStr(),
    daySeason: DaySeason,
    onOpenThoughtReframe: () -> Unit,
    onOpenEveningShutdown: () -> Unit,
    onOpenPocketWins: () -> Unit,
    onOpenStoneSource: (sourceKind: String, entityId: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val stack = remember(
        appState.ev,
        appState.timeBlocks,
        appState.goodDeeds,
        appState.impactDeeds,
        appState.jr,
        appState.relationshipContacts,
        todayIso
    ) {
        SanctuaryDepthEngine.computeTodayCairnStack(appState, todayIso)
    }
    var selectedIdx by remember(stack.stones.size) { mutableIntStateOf((stack.stones.size - 1).coerceAtLeast(0)) }
    var wobbleKick by remember { mutableFloatStateOf(0f) }
    val wobbleAngle by animateFloatAsState(
        targetValue = if (style.reducedMotion) 0f else wobbleKick,
        animationSpec = if (style.reducedMotion) snap() else spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow),
        label = "cairn-wobble"
    )
    LaunchedEffect(wobbleKick) {
        if (wobbleKick != 0f) {
            kotlinx.coroutines.delay(140L)
            wobbleKick = 0f
        }
    }

    val motePhase = if (style.reducedMotion) {
        0f
    } else {
        val pulse = rememberInfiniteTransition(label = "cairn-motes")
        val phase by pulse.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "mote-phase"
        )
        phase
    }

    val selectedStone: CairnStone = stack.stones.getOrElse(selectedIdx) { stack.stones.last() }
    val selPal = style.categoryPalette(selectedStone.categoryKey)
    val seasonPal = style.categoryPalette(daySeason.categoryKey)
    val joyPal = style.categoryPalette("joy")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.cardCorner + 4.dp),
        color = style.surface,
        border = BorderStroke(1.dp, if (stack.hasWarmthGlow) joyPal.border else style.line),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Season header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryIconTile(category = daySeason.categoryKey, size = CategoryTileSize.MD)
                    Column {
                        Text(
                            text = "Today's Living Cairn · ${daySeason.title}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = style.displayFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = daySeason.poeticCue,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                CairnTagBadge(
                    text = if (stack.totalRealActs == 0) "Fresh ground" else "${stack.totalRealActs} stone${if (stack.totalRealActs == 1) "" else "s"}",
                    tint = if (stack.hasWarmthGlow) joyPal.ink else seasonPal.ink,
                    background = if (stack.hasWarmthGlow) joyPal.soft else seasonPal.soft,
                    border = if (stack.hasWarmthGlow) joyPal.border else seasonPal.border
                )
            }

            // Organic Stacked Stone Canvas
            val stoneColors = stack.stones.map { s ->
                val p = style.categoryPalette(s.categoryKey)
                Triple(p.main, p.soft, p.border)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surfaceSunken,
                border = BorderStroke(1.dp, style.line),
                tonalElevation = 0.dp
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(192.dp)
                        .pointerInput(stack.stones) {
                            detectTapGestures { tap ->
                                val baseY = size.height - 22.dp.toPx()
                                var yCursor = baseY
                                var tapped = -1
                                stack.stones.forEachIndexed { idx, stone ->
                                    val h = 22.dp.toPx() * stone.heightFactor
                                    val top = yCursor - h
                                    if (tap.y in (top - 4.dp.toPx())..(yCursor + 4.dp.toPx())) {
                                        tapped = idx
                                    }
                                    yCursor -= (h - 2.dp.toPx())
                                }
                                if (tapped >= 0) {
                                    selectedIdx = tapped
                                    wobbleKick = if (tapped % 2 == 0) 2.2f else -2.2f
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                        .semantics {
                            contentDescription = "Your living cairn has ${stack.totalRealActs} real stone acts today. Use the chips below to inspect each stone."
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val centerX = w / 2f
                    val baseY = h - 22.dp.toPx()

                    // Soft golden kindness aura behind stack when warmth is present
                    if (stack.hasWarmthGlow) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    joyPal.main.copy(alpha = 0.22f + 0.06f * sin(motePhase)),
                                    joyPal.soft.copy(alpha = 0f)
                                ),
                                center = Offset(centerX, h * 0.48f),
                                radius = h * 0.56f
                            ),
                            radius = h * 0.56f,
                            center = Offset(centerX, h * 0.48f)
                        )
                    }

                    // Gentle floating sunlit motes / fireflies
                    val moteAnchors = listOf(0.18f to 0.28f, 0.80f to 0.24f, 0.28f to 0.58f, 0.74f to 0.52f, 0.50f to 0.14f)
                    moteAnchors.forEachIndexed { idx, (mx, my) ->
                        val dy = sin(motePhase + idx * 1.3f) * 6.dp.toPx()
                        val alpha = 0.28f + 0.22f * abs(sin(motePhase * 0.8f + idx))
                        drawCircle(
                            color = (if (stack.hasWarmthGlow) joyPal.main else seasonPal.main).copy(alpha = alpha),
                            radius = (if (idx % 2 == 0) 3.dp else 2.dp).toPx(),
                            center = Offset(w * mx, h * my + dy)
                        )
                    }

                    // Soft mossy earth base mound
                    drawRoundRect(
                        color = style.categoryPalette("health").border.copy(alpha = 0.65f),
                        topLeft = Offset(centerX - 108.dp.toPx(), baseY - 3.dp.toPx()),
                        size = Size(216.dp.toPx(), 12.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    // Draw river stones bottom-up
                    var yCursor = baseY
                    stack.stones.forEachIndexed { idx, stone ->
                        val stoneH = (21.dp.toPx() * stone.heightFactor).coerceIn(16.dp.toPx(), 26.dp.toPx())
                        val stoneW = (w * 0.52f * stone.widthRatio).coerceIn(58.dp.toPx(), 196.dp.toPx())
                        val top = yCursor - stoneH
                        val left = centerX - stoneW / 2f
                        val isSel = idx == selectedIdx
                        val (mainCol, softCol, borderCol) = stoneColors[idx]
                        val rotationDeg = stone.tiltDeg + wobbleAngle * ((idx + 1).toFloat() / stack.stones.size.coerceAtLeast(1))

                        rotate(degrees = rotationDeg, pivot = Offset(centerX, top + stoneH / 2f)) {
                            if (stone.glow || isSel) {
                                drawRoundRect(
                                    color = (if (stone.glow) joyPal.main else mainCol).copy(alpha = if (isSel) 0.28f else 0.16f),
                                    topLeft = Offset(left - 4.dp.toPx(), top - 3.dp.toPx()),
                                    size = Size(stoneW + 8.dp.toPx(), stoneH + 6.dp.toPx()),
                                    cornerRadius = CornerRadius(stoneH * 0.65f, stoneH * 0.65f)
                                )
                            }
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(softCol, mainCol.copy(alpha = 0.52f))
                                ),
                                topLeft = Offset(left, top),
                                size = Size(stoneW, stoneH),
                                cornerRadius = CornerRadius(stoneH * 0.58f, stoneH * 0.58f)
                            )
                            drawRoundRect(
                                color = if (isSel) mainCol else borderCol,
                                topLeft = Offset(left, top),
                                size = Size(stoneW, stoneH),
                                cornerRadius = CornerRadius(stoneH * 0.58f, stoneH * 0.58f),
                                style = Stroke(width = if (isSel) 2.2.dp.toPx() else 1.2.dp.toPx())
                            )
                            // Soft top sunlit pebble glint
                            drawRoundRect(
                                color = style.surface.copy(alpha = 0.45f),
                                topLeft = Offset(left + stoneW * 0.18f, top + 3.dp.toPx()),
                                size = Size(stoneW * 0.40f, 3.2.dp.toPx()),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                        yCursor -= (stoneH - 2.dp.toPx())
                    }
                }
            }

            // Accessible Stone Chip Inspector (48dp touch height for TalkBack + quick tap)
            if (stack.stones.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    stack.stones.forEachIndexed { idx, stone ->
                        val active = idx == selectedIdx
                        val p = style.categoryPalette(stone.categoryKey)
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Tab) {
                                    selectedIdx = idx
                                    wobbleKick = if (idx % 2 == 0) 1.8f else -1.8f
                                }
                                .semantics {
                                    role = Role.Tab
                                    selected = active
                                    contentDescription = "${stone.label}: ${stone.subtitle}"
                                },
                            shape = RoundedCornerShape(style.controlCorner),
                            color = if (active) p.soft else style.surfaceSunken,
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) p.main else style.line),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(p.main)
                                )
                                Text(
                                    text = stone.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) p.ink else style.text2,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Active stone detail line + ritual caption
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = RoundedCornerShape(style.smallCorner + 2.dp),
                color = selPal.soft,
                border = BorderStroke(1.dp, selPal.border),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryGlyph(category = selectedStone.categoryKey, size = 15.dp, tint = selPal.main)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedStone.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = selPal.ink
                        )
                        Text(
                            text = "${selectedStone.subtitle} · ${stack.caption}",
                            style = MaterialTheme.typography.labelSmall,
                            color = selPal.ink.copy(alpha = 0.85f)
                        )
                    }
                    if (selectedStone.sourceKind != "foundation") {
                        CairnSecondaryButton(
                            onClick = { onOpenStoneSource(selectedStone.sourceKind, selectedStone.entityId) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Open", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Deep Psychological Ritual Launchers
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnSecondaryButton(
                    onClick = onOpenThoughtReframe,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Brain, contentDescription = null, tint = style.categoryPalette("learning").main, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Thought Reframe", style = MaterialTheme.typography.labelMedium)
                }
                CairnSecondaryButton(
                    onClick = onOpenEveningShutdown,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Moon, contentDescription = null, tint = style.categoryPalette("rest").main, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Evening Closure", style = MaterialTheme.typography.labelMedium)
                }
                CairnSecondaryButton(
                    onClick = onOpenPocketWins,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Sparkles, contentDescription = null, tint = joyPal.main, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Pocket Wins", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/**
 * Self-Determination Theory (Autonomy, Competence, Relatedness) 3-need fulfillment card
 * computed directly from the last 7 days of real AppState.
 */
@Composable
fun SdtNourishmentCard(
    pulse: SdtNourishmentPulse,
    onRefillNeed: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val lowPal = style.categoryPalette(pulse.lowestNeed.categoryKey)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Core Needs Balance (7d)",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = style.displayFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = pulse.whisper,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }

            pulse.gauges.forEach { gauge ->
                val pal = style.categoryPalette(gauge.categoryKey)
                val frac = (gauge.score / 100f).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CategoryGlyph(category = gauge.categoryKey, size = 14.dp, tint = pal.main)
                            Text(
                                text = gauge.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                        }
                        Text(
                            text = "${gauge.score}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = pal.ink
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    ) {
                        drawRoundRect(
                            color = pal.soft,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                        if (frac > 0f) {
                            drawRoundRect(
                                color = pal.main,
                                topLeft = Offset.Zero,
                                size = Size(size.width * frac, size.height),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                            )
                        }
                    }
                    Text(
                        text = gauge.evidenceSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(style.smallCorner + 2.dp),
                color = lowPal.soft,
                border = BorderStroke(1.dp, lowPal.border),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pulse.lowestNeed.refillPrompt,
                        style = MaterialTheme.typography.labelSmall,
                        color = lowPal.ink,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    CairnSecondaryButton(
                        onClick = { onRefillNeed(pulse.lowestNeed.id) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Refill", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/**
 * Real Behavioral Strength Mirror — anti-impostor-syndrome evidence ledger.
 */
@Composable
fun StrengthMirrorCard(
    strengths: List<StrengthProofItem>,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Strength Mirror · Real Proof",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = style.displayFontFamily),
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "On days self-doubt whispers you are falling short, let your own history speak kindly.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            strengths.forEach { item ->
                val pal = style.categoryPalette(item.categoryKey)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(style.smallCorner + 2.dp))
                        .background(pal.soft.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryIconTile(category = item.categoryKey, size = CategoryTileSize.SM)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = pal.ink
                        )
                        Text(
                            text = item.proofLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = pal.ink.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = "${item.count}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = pal.ink
                    )
                }
            }
        }
    }
}

/**
 * Honest mood-vs-care pattern correlations card (only renders real data).
 */
@Composable
fun CareCorrelationsCard(
    insights: List<CareCorrelationInsight>,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "What Quietly Lifts Your Mood",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = style.displayFontFamily),
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            if (insights.isEmpty()) {
                Text(
                    text = "Save mood check-ins on at least two different days alongside practices or kindness acts to reveal your personal lift patterns.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                insights.forEach { cor ->
                    val pal = style.categoryPalette(cor.categoryKey)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(style.smallCorner + 2.dp),
                        color = pal.soft,
                        border = BorderStroke(1.dp, pal.border),
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = cor.headline,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = pal.ink
                            )
                            Text(
                                text = cor.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.ink.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated organic breathing river stone for State Reset with synchronized gentle haptics.
 */
@Composable
fun BreathingRiverStone(
    elapsedSeconds: Int,
    isRunning: Boolean,
    categoryKey: String = "health",
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val pal = style.categoryPalette(categoryKey)
    val phase = remember(elapsedSeconds) { SanctuaryDepthEngine.breathingPhaseAtSecond(elapsedSeconds) }

    LaunchedEffect(phase.phaseIndex, isRunning) {
        if (isRunning) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isRunning) phase.targetScale else 0.72f,
        animationSpec = if (style.reducedMotion) snap() else tween(durationMillis = 1600, easing = FastOutSlowInEasing),
        label = "breathing-stone-scale"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.size(132.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(132.dp)
                    .semantics {
                        contentDescription = "Breathing stone pacer: ${phase.label}"
                    }
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension * 0.48f
                // Outer soft watercolor halo
                drawCircle(
                    color = pal.soft,
                    radius = maxR * (0.58f + scale * 0.42f),
                    center = center
                )
                // Middle breathing ring
                drawCircle(
                    color = pal.border.copy(alpha = 0.85f),
                    radius = maxR * (0.44f + scale * 0.34f),
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
                // Inner warm river stone
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(pal.soft, pal.main.copy(alpha = 0.72f)),
                        center = Offset(center.x - 8.dp.toPx(), center.y - 8.dp.toPx()),
                        radius = maxR * 0.65f
                    ),
                    radius = maxR * (0.28f + scale * 0.24f),
                    center = center
                )
            }
            Text(
                text = if (isRunning) phase.label.split(" ").first() else "Ready",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = style.displayFontFamily),
                fontWeight = FontWeight.SemiBold,
                color = pal.ink,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        Text(
            text = if (isRunning) phase.guidance else "Tap Begin reset to breathe with the stone (4-4-4-4).",
            style = MaterialTheme.typography.labelSmall,
            color = style.text2
        )
    }
}

/**
 * Interactive 3-step CBT Thought Reframe studio turning harsh inner-critic loops
 * into grounded, compassionate balanced thoughts saved directly into Reflect.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThoughtReframeDialog(
    onDismiss: () -> Unit,
    onSaveReframe: (ThoughtReframeDraft) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var harshThought by rememberSaveable { mutableStateOf("") }
    var selectedTrapId by rememberSaveable { mutableStateOf(CognitiveTrap.ALL_OR_NOTHING.id) }
    var groundedReframe by rememberSaveable { mutableStateOf("") }
    var beliefAfter by rememberSaveable { mutableIntStateOf(72) }

    val trap = remember(selectedTrapId) {
        CognitiveTrap.entries.firstOrNull { it.id == selectedTrapId } ?: CognitiveTrap.ALL_OR_NOTHING
    }
    val trapPal = style.categoryPalette(trap.categoryKey)
    val draft = remember(harshThought, trap, groundedReframe, beliefAfter) {
        ThoughtReframeDraft(harshThought, trap, groundedReframe, beliefAfter)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryIconTile(category = "learning", size = CategoryTileSize.MD) { tint ->
                            Icon(CairnIcons.Brain, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                        }
                        Column {
                            Text(
                                text = "Thought Reframe Studio",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = style.displayFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "Soften your inner critic into a calmer, truer view.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close Thought Reframe" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(CairnIcons.X, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                    }
                }

                OutlinedTextField(
                    value = harshThought,
                    onValueChange = { harshThought = it },
                    minLines = 2,
                    maxLines = 4,
                    label = { Text("1. Catch the heavy thought") },
                    placeholder = { Text("e.g., I got behind today, so I am hopeless at routines.") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "2. Spot the thinking pattern (no blame)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CognitiveTrap.entries.forEach { t ->
                        CairnSelectChip(
                            label = t.label,
                            selected = t == trap,
                            isEmberHighlight = false,
                            onClick = { selectedTrapId = t.id },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(style.cardCorner),
                    color = trapPal.soft,
                    border = BorderStroke(1.dp, trapPal.border),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = trap.gentleExplanation,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = trapPal.ink
                        )
                        Text(
                            text = trap.reframeHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = trapPal.ink.copy(alpha = 0.86f)
                        )
                    }
                }

                OutlinedTextField(
                    value = groundedReframe,
                    onValueChange = { groundedReframe = it },
                    minLines = 2,
                    maxLines = 4,
                    label = { Text("3. Write a kinder, balanced thought") },
                    placeholder = { Text("e.g., One slow afternoon is human. My small steps this week still count.") },
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "How true does this kinder view feel?",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        Text(
                            text = "$beliefAfter%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.emberText
                        )
                    }
                    CairnSlider(
                        value = beliefAfter.toFloat(),
                        onValueChange = { beliefAfter = it.roundToInt().coerceIn(0, 100) },
                        valueRange = 0f..100f
                    )
                }

                CairnPrimaryButton(
                    onClick = {
                        onSaveReframe(draft)
                        onDismiss()
                    },
                    containerColor = style.ember,
                    contentColor = style.onEmber,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Reframe to Reflect", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Zeigarnik Evening Shutdown & Letting Go Ritual dialog:
 * Lets the user gently carry real unfinished today blocks to tomorrow, release loops with grace,
 * name 3 tiny moments of gratitude, and seal the day with permission to rest.
 */
@Composable
fun EveningShutdownDialog(
    appState: AppState,
    todayIso: String = DateTimeUtils.todayStr(),
    onDismiss: () -> Unit,
    onCarryBlockToTomorrow: (String) -> Unit,
    onSealEveningShutdown: (
        gratitudes: List<String>,
        carriedTitles: List<String>,
        releasedTitles: List<String>,
        closingNote: String
    ) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val openBlocks = remember(appState.timeBlocks, todayIso) {
        SanctuaryDepthEngine.collectOpenTodayBlocks(appState, todayIso)
    }
    val handledIds = remember { mutableStateListOf<String>() }
    val carriedTitles = remember { mutableStateListOf<String>() }
    val releasedTitles = remember { mutableStateListOf<String>() }

    var grat1 by rememberSaveable { mutableStateOf("") }
    var grat2 by rememberSaveable { mutableStateOf("") }
    var grat3 by rememberSaveable { mutableStateOf("") }
    var closingNote by rememberSaveable { mutableStateOf("") }

    val restPal = style.categoryPalette("rest")
    val joyPal = style.categoryPalette("joy")
    val remaining = openBlocks.filterNot { it.id in handledIds }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = style.surface,
            border = BorderStroke(1.dp, restPal.border),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryIconTile(category = "rest", size = CategoryTileSize.MD)
                        Column {
                            Text(
                                text = "Evening Closure",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = style.displayFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "Park open loops cleanly so your mind can truly rest.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close Evening Closure" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(CairnIcons.X, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                    }
                }

                // Real unfinished loops from today
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(style.cardCorner),
                    color = restPal.soft,
                    border = BorderStroke(1.dp, restPal.border),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (remaining.isEmpty()) "All open loops are tucked in" else "Unfinished today (${remaining.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = restPal.ink
                        )
                        if (remaining.isEmpty()) {
                            Text(
                                text = "Nothing tugging at your sleeve tonight. Enjoy the quiet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = restPal.ink.copy(alpha = 0.85f)
                            )
                        } else {
                            remaining.take(5).forEach { blk ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(style.smallCorner + 2.dp),
                                    color = style.surface.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, restPal.border),
                                    tonalElevation = 0.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = blk.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = style.text,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CairnSecondaryButton(
                                                onClick = {
                                                    onCarryBlockToTomorrow(blk.id)
                                                    handledIds += blk.id
                                                    carriedTitles += blk.title
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) {
                                                Text("Carry to tomorrow", style = MaterialTheme.typography.labelSmall)
                                            }
                                            CairnSecondaryButton(
                                                onClick = {
                                                    handledIds += blk.id
                                                    releasedTitles += blk.title
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) {
                                                Text("Release gently", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Three tiny good things worth keeping",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                OutlinedTextField(
                    value = grat1,
                    onValueChange = { grat1 = it },
                    singleLine = true,
                    label = { Text("One warm moment") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = grat2,
                    onValueChange = { grat2 = it },
                    singleLine = true,
                    label = { Text("One effort you appreciate in yourself") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = grat3,
                    onValueChange = { grat3 = it },
                    singleLine = true,
                    label = { Text("One small comfort around you (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = style.line, thickness = 1.dp)

                OutlinedTextField(
                    value = closingNote,
                    onValueChange = { closingNote = it },
                    minLines = 1,
                    maxLines = 3,
                    label = { Text("Permission to rest note") },
                    placeholder = { Text("I did enough for today. Rest is part of the work.") },
                    modifier = Modifier.fillMaxWidth()
                )

                CairnPrimaryButton(
                    onClick = {
                        onSealEveningShutdown(
                            listOf(grat1, grat2, grat3),
                            carriedTitles.toList(),
                            releasedTitles.toList(),
                            closingNote
                        )
                        onDismiss()
                    },
                    containerColor = joyPal.main,
                    contentColor = style.onEmber,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Moon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Seal Today & Rest", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Compact pastel radial progress ring for RelationshipContact cadence cards.
 */
@Composable
fun ContactCadenceRing(
    daysSince: Int,
    targetCadenceDays: Int,
    isOverdue: Boolean,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val rosePal = style.categoryPalette("relationships")
    val safeTarget = targetCadenceDays.coerceAtLeast(1)
    val remainingFrac = if (isOverdue) 0.12f else ((safeTarget - daysSince).toFloat() / safeTarget.toFloat()).coerceIn(0.12f, 1f)
    val activeCol = if (isOverdue) style.ember else rosePal.main

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = 3.5.dp.toPx()
            drawArc(
                color = rosePal.soft,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeCol,
                startAngle = -90f,
                sweepAngle = 360f * remainingFrac,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = if (isOverdue) "!" else "${(safeTarget - daysSince).coerceAtLeast(0)}d",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
            fontWeight = FontWeight.SemiBold,
            color = if (isOverdue) style.emberText else rosePal.ink
        )
    }
}

/**
 * Deep personalized Relationship Check-In composer dialog with cadence ring,
 * 4 tone-selected message drafts interpolated with the person's actual name,
 * 1-tap Copy, personal memory note, and real channel check-in buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WarmConnectionSheetDialog(
    contact: RelationshipContact,
    todayIso: String = DateTimeUtils.todayStr(),
    onDismiss: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onLogCheckIn: (contactId: String, channelUsed: String, note: String?) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val clipboard = LocalClipboardManager.current
    val rosePal = style.categoryPalette("relationships")
    val starters = remember(contact) { SanctuaryDepthEngine.buildConversationStarters(contact) }
    var selectedStarterId by remember(contact.id) { mutableStateOf(starters.first().id) }
    val activeStarter = remember(starters, selectedStarterId) {
        starters.firstOrNull { it.id == selectedStarterId } ?: starters.first()
    }
    var personalNote by rememberSaveable(contact.id) { mutableStateOf("") }
    var copied by remember(selectedStarterId) { mutableStateOf(false) }

    val daysSince = if (contact.lastCheckInDate.isBlank()) contact.targetCadenceDays
    else DateTimeUtils.daysBetween(contact.lastCheckInDate, todayIso).coerceAtLeast(0)
    val isOverdue = daysSince >= contact.targetCadenceDays.coerceAtLeast(1)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = style.surface,
            border = BorderStroke(1.dp, rosePal.border),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ContactCadenceRing(
                            daysSince = daysSince,
                            targetCadenceDays = contact.targetCadenceDays,
                            isOverdue = isOverdue,
                            size = 46.dp
                        )
                        Column {
                            Text(
                                text = contact.name,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = style.displayFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "${contact.relationshipType.replaceFirstChar { it.uppercase(java.util.Locale.ROOT) }} · ${contact.totalCheckIns} check-ins · every ${contact.targetCadenceDays}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close connection composer" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(CairnIcons.X, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                    }
                }

                if (!contact.notes.isNullOrBlank()) {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Text(
                            text = "Remembered note: ${contact.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }

                Text(
                    text = "Pick a warm starter tailored for ${contact.name}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    starters.forEach { st ->
                        CairnSelectChip(
                            label = st.tone,
                            selected = st.id == activeStarter.id,
                            isEmberHighlight = false,
                            onClick = { selectedStarterId = st.id },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                val stPal = style.categoryPalette(activeStarter.categoryKey)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(style.cardCorner),
                    color = stPal.soft,
                    border = BorderStroke(1.dp, stPal.border),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "\"${activeStarter.message}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = stPal.ink
                        )
                        CairnSecondaryButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(activeStarter.message))
                                copied = true
                                onCopiedMessage("Copied note for ${contact.name}")
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = if (copied) CairnIcons.Check else CairnIcons.Copy,
                                contentDescription = null,
                                tint = if (copied) style.ok else style.text,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(if (copied) "Copied message" else "Copy message", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                OutlinedTextField(
                    value = personalNote,
                    onValueChange = { personalNote = it },
                    singleLine = true,
                    label = { Text("Memory note (optional)") },
                    placeholder = { Text("e.g., Asked about their trip next month") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Mark how you connected",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("text" to "Text", "call" to "Call", "coffee" to "Coffee", "in_person" to "In Person").forEach { (ch, label) ->
                        CairnPrimaryButton(
                            onClick = {
                                onLogCheckIn(contact.id, ch, personalNote.trim().ifBlank { null })
                                onDismiss()
                            },
                            containerColor = rosePal.main,
                            contentColor = style.onEmber,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
