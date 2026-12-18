package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.FieldbookShapeIds
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.util.Locale

/**
 * Monochrome Ink & Ember line-art stamp for each Fieldbook knowledge shape.
 * Reuses a single remembered Path instance inside Canvas (zero per-frame allocations)
 * and provides explicit TalkBack descriptions.
 */
@Composable
fun FieldbookTypeStamp(
    shapeId: String,
    accentEmber: Boolean = false,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val meta = remember(shapeId) { FieldbookEngine.shapeMeta(shapeId) }
    val strokeColor = if (accentEmber) style.emberText else style.text
    val bgColor = if (accentEmber) style.emberSoft else style.surfaceSunken
    val borderColor = if (accentEmber) style.ember.copy(alpha = 0.48f) else style.lineStrong
    val drawPath = remember { Path() }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(style.controlCorner))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(style.controlCorner))
            .semantics {
                contentDescription = "${meta.label} guide mark"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.66f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val thinStroke = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath.reset()

            when (shapeId) {
                FieldbookShapeIds.REMEMBER_CARD -> {
                    // Notched index card with top tab & crisp recall underline
                    drawPath.moveTo(w * 0.14f, h * 0.24f)
                    drawPath.lineTo(w * 0.44f, h * 0.24f)
                    drawPath.lineTo(w * 0.52f, h * 0.16f)
                    drawPath.lineTo(w * 0.86f, h * 0.16f)
                    drawPath.lineTo(w * 0.86f, h * 0.84f)
                    drawPath.lineTo(w * 0.14f, h * 0.84f)
                    drawPath.close()
                    drawPath(drawPath, color = strokeColor, style = stroke)
                    drawLine(strokeColor, Offset(w * 0.26f, h * 0.44f), Offset(w * 0.74f, h * 0.44f), stroke.width, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.26f, h * 0.62f), Offset(w * 0.58f, h * 0.62f), thinStroke.width, StrokeCap.Round)
                }
                FieldbookShapeIds.RECIPE -> {
                    // Small plate outline (concentric circles) + three distinct ingredient marks
                    drawCircle(strokeColor, radius = w * 0.27f, center = Offset(w * 0.60f, h * 0.56f), style = stroke)
                    drawCircle(strokeColor, radius = w * 0.14f, center = Offset(w * 0.60f, h * 0.56f), style = thinStroke)
                    // 3 ingredient dots/dashes on the left prep margin
                    drawCircle(strokeColor, radius = w * 0.055f, center = Offset(w * 0.18f, h * 0.28f))
                    drawCircle(strokeColor, radius = w * 0.055f, center = Offset(w * 0.18f, h * 0.52f))
                    drawCircle(strokeColor, radius = w * 0.055f, center = Offset(w * 0.18f, h * 0.76f))
                    // Small knife/prep slash above plate
                    drawLine(strokeColor, Offset(w * 0.46f, h * 0.16f), Offset(w * 0.74f, h * 0.16f), thinStroke.width, StrokeCap.Round)
                }
                FieldbookShapeIds.SITUATION_GUIDE -> {
                    // Paired speech frames with tail notches
                    drawPath.moveTo(w * 0.10f, h * 0.16f)
                    drawPath.lineTo(w * 0.64f, h * 0.16f)
                    drawPath.lineTo(w * 0.64f, h * 0.50f)
                    drawPath.lineTo(w * 0.28f, h * 0.50f)
                    drawPath.lineTo(w * 0.16f, h * 0.60f)
                    drawPath.lineTo(w * 0.16f, h * 0.50f)
                    drawPath.lineTo(w * 0.10f, h * 0.50f)
                    drawPath.close()
                    drawPath(drawPath, color = strokeColor, style = stroke)
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(w * 0.36f, h * 0.56f),
                        size = Size(w * 0.54f, h * 0.30f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                        style = stroke
                    )
                }
                FieldbookShapeIds.DECISION_GUIDE -> {
                    // Branching fork with clear outcome nodes
                    drawLine(strokeColor, Offset(w * 0.50f, h * 0.86f), Offset(w * 0.50f, h * 0.48f), stroke.width, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.22f, h * 0.24f), stroke.width, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.78f, h * 0.24f), stroke.width, StrokeCap.Round)
                    drawCircle(strokeColor, radius = w * 0.085f, center = Offset(w * 0.22f, h * 0.22f), style = stroke)
                    drawCircle(strokeColor, radius = w * 0.085f, center = Offset(w * 0.78f, h * 0.22f), style = stroke)
                    drawCircle(strokeColor, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.86f))
                }
                FieldbookShapeIds.SKILL_PATH -> {
                    // Stacked balanced cairn stones along a subtle center spine
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(w * 0.14f, h * 0.68f),
                        size = Size(w * 0.72f, h * 0.18f),
                        cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
                        style = stroke
                    )
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(w * 0.22f, h * 0.44f),
                        size = Size(w * 0.56f, h * 0.17f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                        style = stroke
                    )
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(w * 0.34f, h * 0.20f),
                        size = Size(w * 0.32f, h * 0.17f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                        style = stroke
                    )
                }
                FieldbookShapeIds.TROUBLESHOOTING_GUIDE -> {
                    // Safe-check shield/triangle with clear diagnostic mark
                    drawPath.moveTo(w * 0.50f, h * 0.14f)
                    drawPath.lineTo(w * 0.86f, h * 0.82f)
                    drawPath.lineTo(w * 0.14f, h * 0.82f)
                    drawPath.close()
                    drawPath(drawPath, color = strokeColor, style = stroke)
                    drawLine(strokeColor, Offset(w * 0.50f, h * 0.38f), Offset(w * 0.50f, h * 0.58f), stroke.width, StrokeCap.Round)
                    drawCircle(strokeColor, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.70f))
                }
                FieldbookShapeIds.CHECKLIST -> {
                    // Crisp ticked slate
                    drawPath.moveTo(w * 0.16f, h * 0.34f)
                    drawPath.lineTo(w * 0.26f, h * 0.44f)
                    drawPath.lineTo(w * 0.42f, h * 0.24f)
                    drawPath(drawPath, color = strokeColor, style = stroke)
                    drawLine(strokeColor, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.84f, h * 0.34f), stroke.width, StrokeCap.Round)
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(w * 0.18f, h * 0.58f),
                        size = Size(w * 0.18f, h * 0.18f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                        style = thinStroke
                    )
                    drawLine(strokeColor, Offset(w * 0.46f, h * 0.67f), Offset(w * 0.84f, h * 0.67f), stroke.width, StrokeCap.Round)
                }
                FieldbookShapeIds.REFERENCE_GUIDE -> {
                    // Source seal ring + bookmark ribbon
                    drawCircle(strokeColor, radius = w * 0.27f, center = Offset(w * 0.50f, h * 0.43f), style = stroke)
                    drawLine(strokeColor, Offset(w * 0.38f, h * 0.43f), Offset(w * 0.62f, h * 0.43f), stroke.width, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.38f, h * 0.70f), Offset(w * 0.50f, h * 0.86f), stroke.width, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.62f, h * 0.70f), Offset(w * 0.50f, h * 0.86f), stroke.width, StrokeCap.Round)
                }
                FieldbookShapeIds.PROJECT_GUIDE -> {
                    // Nested modular blocks connected by reference stem
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(w * 0.12f, h * 0.16f),
                        size = Size(w * 0.34f, h * 0.30f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                        style = stroke
                    )
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(w * 0.54f, h * 0.52f),
                        size = Size(w * 0.34f, h * 0.30f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                        style = stroke
                    )
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(w * 0.12f, h * 0.56f),
                        size = Size(w * 0.26f, h * 0.22f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                        style = thinStroke
                    )
                    drawLine(strokeColor, Offset(w * 0.46f, h * 0.32f), Offset(w * 0.71f, h * 0.32f), stroke.width, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.71f, h * 0.32f), Offset(w * 0.71f, h * 0.52f), stroke.width, StrokeCap.Round)
                }
                else -> {
                    // STEP_GUIDE: Connected numbered stones (1 -> 2 -> 3 progression rungs)
                    drawLine(strokeColor, Offset(w * 0.20f, h * 0.26f), Offset(w * 0.20f, h * 0.74f), thinStroke.width, StrokeCap.Round)
                    drawCircle(strokeColor, radius = w * 0.08f, center = Offset(w * 0.20f, h * 0.24f), style = stroke)
                    drawCircle(strokeColor, radius = w * 0.08f, center = Offset(w * 0.20f, h * 0.50f), style = stroke)
                    drawCircle(strokeColor, radius = w * 0.08f, center = Offset(w * 0.20f, h * 0.76f), style = stroke)
                    drawLine(strokeColor, Offset(w * 0.36f, h * 0.24f), Offset(w * 0.84f, h * 0.24f), stroke.width, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.36f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), stroke.width, StrokeCap.Round)
                    drawLine(strokeColor, Offset(w * 0.36f, h * 0.76f), Offset(w * 0.72f, h * 0.76f), stroke.width, StrokeCap.Round)
                }
            }
        }
    }
}

/**
 * Tactile Ink & Ember pressed-line ruling accent strip used gently on pinned cover cards
 * without reducing body text contrast.
 */
@Composable
fun FieldbookPressedMarginRule(
    accentEmber: Boolean = true,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val ruleColor = if (accentEmber) style.ember.copy(alpha = 0.26f) else style.lineStrong
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
    ) {
        val y = size.height / 2f
        drawLine(
            color = ruleColor,
            start = Offset(0f, y - 1.5.dp.toPx()),
            end = Offset(size.width, y - 1.5.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = style.line,
            start = Offset(0f, y + 1.5.dp.toPx()),
            end = Offset(size.width * 0.72f, y + 1.5.dp.toPx()),
            strokeWidth = 0.75.dp.toPx()
        )
    }
}

/**
 * Curated mini-collage of a collection's own guides (shows up to 3 tiny cover tiles).
 */
@Composable
fun FieldbookCollectionCoverCollage(
    guides: List<FieldbookGuide>,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val preview = remember(guides) { guides.take(3) }
    if (preview.isEmpty()) {
        Box(
            modifier = modifier
                .size(width = 64.dp, height = 42.dp)
                .clip(RoundedCornerShape(style.smallCorner))
                .background(style.surfaceSunken)
                .border(1.dp, style.line, RoundedCornerShape(style.smallCorner)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "OPEN",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CairnMonoFamily,
                color = style.text3
            )
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            preview.forEach { g ->
                FieldbookTypeStamp(
                    shapeId = g.shape,
                    accentEmber = g.pinned,
                    size = 28.dp
                )
            }
        }
    }
}

/**
 * Compact visual sample of a finished guide rendered inline inside creation choices
 * so the user recognizes the layout before selecting.
 */
@Composable
fun FieldbookShapePreviewCard(
    shapeId: String,
    title: String,
    snippet: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val meta = remember(shapeId) { FieldbookEngine.shapeMeta(shapeId) }
    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surfaceSunken,
        border = BorderStroke(1.dp, style.ember.copy(alpha = 0.35f)),
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(if (compact) 10.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FieldbookTypeStamp(shapeId = shapeId, accentEmber = true, size = if (compact) 32.dp else 38.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = meta.label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
