package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Flat Preview Ink & Ember card (rounded-xl = 12dp * radiusFactor, 1dp hairline border, zero elevation blur).
 */
@Composable
fun CairnCard(
    modifier: Modifier = Modifier,
    color: Color? = null,
    borderColor: Color? = null,
    cornerRadius: Dp? = null,
    contentPadding: PaddingValues? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val radius = cornerRadius ?: style.cardCorner
    val pad = contentPadding ?: PaddingValues(style.cardPadding)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius),
        color = color ?: style.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor ?: style.line)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(pad),
            verticalArrangement = Arrangement.spacedBy(style.listSpacing),
            content = content
        )
    }
}

/**
 * Nested sunken container matching Preview `bg-[var(--surface-sunken)] border border-[var(--line)] rounded-lg`.
 */
@Composable
fun CairnSunkenBox(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    cornerRadius: Dp? = null,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    fillMaxWidth: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        modifier = if (fillMaxWidth) modifier.fillMaxWidth() else modifier,
        shape = RoundedCornerShape(cornerRadius ?: style.controlCorner),
        color = style.surfaceSunken,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor ?: style.line)
    ) {
        Column(
            modifier = (if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

/**
 * Preview primary rectangular-rounded Ink/Ivory CTA button (rounded-[10px], zero capsule bulge, 48dp touch height).
 */
@Composable
fun CairnPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val bg = containerColor ?: style.primary
    val fg = contentColor ?: style.onPrimary
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(style.controlCorner),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = style.surfaceSunken,
            disabledContentColor = style.text3
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * Preview secondary outlined/sunken crisp button (rounded-[10px], 1dp border, 48dp min touch height).
 */
@Composable
fun CairnSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isActive: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val style = LocalSanctuaryStyle.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(style.controlCorner),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isActive) style.emberSoft else style.surfaceSunken,
            contentColor = if (isActive) style.emberText else style.text,
            disabledContainerColor = style.surfaceSunken,
            disabledContentColor = style.text3
        ),
        border = BorderStroke(1.dp, if (isActive) style.ember.copy(alpha = 0.45f) else style.lineStrong),
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * Preview crisp flat tag badge (rounded-md = 6-8dp, NOT oversized Material pill).
 */
@Composable
fun CairnTagBadge(
    text: String,
    modifier: Modifier = Modifier,
    isEmber: Boolean = false,
    tint: Color? = null,
    background: Color? = null,
    border: Color? = null
) {
    val style = LocalSanctuaryStyle.current
    val bg = background ?: if (isEmber) style.emberSoft else style.surfaceSunken
    val fg = tint ?: if (isEmber) style.emberText else style.text2
    val bd = border ?: if (isEmber) style.ember.copy(alpha = 0.35f) else style.line
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(style.smallCorner),
        color = bg,
        border = BorderStroke(1.dp, bd),
        tonalElevation = 0.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Section kicker matching Preview `text-[11px] font-medium uppercase tracking-wider text-[var(--text-2)]`.
 */
@Composable
fun CairnKickerHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingActionLabel: String? = null,
    onTrailingAction: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = CairnSectionKicker,
            color = style.text2,
            modifier = Modifier.semantics { heading() }
        )
        if (trailingActionLabel != null && onTrailingAction != null) {
            Text(
                text = trailingActionLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = style.emberText,
                modifier = Modifier
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable(role = Role.Button, onClick = onTrailingAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

/**
 * Preview segmented bar (bg-[var(--surface-sunken)] p-1 rounded-lg, active button primary/onPrimary).
 */
@Composable
fun <T> CairnSegmentBar(
    items: List<Pair<T, String>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surfaceSunken,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEach { (value, label) ->
                val active = value == selectedValue
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .clickable(role = Role.Tab) { onSelect(value) }
                        .semantics {
                            role = Role.Tab
                            selected = active
                            contentDescription = label
                            if (active) stateDescription = "Selected"
                        },
                    shape = RoundedCornerShape(style.smallCorner),
                    color = if (active) style.primary else Color.Transparent,
                    tonalElevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) style.onPrimary else style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean Preview-style flat switch (44x24 track + 18dp circular thumb, inside 48dp accessible hit box).
 */
@Composable
fun CairnSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescriptionLabel: String? = null
) {
    val style = LocalSanctuaryStyle.current
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch
            ) { onCheckedChange(!checked) }
            .semantics {
                role = Role.Switch
                stateDescription = if (checked) "On" else "Off"
                if (contentDescriptionLabel != null) {
                    contentDescription = contentDescriptionLabel
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 24.dp)
                .clip(CircleShape)
                .background(if (checked) style.ember else style.surfaceSunken)
                .border(1.dp, if (checked) style.ember else style.lineStrong, CircleShape)
                .padding(horizontal = 3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (checked) style.onEmber else style.text2)
            )
        }
    }
}

/**
 * Clean slim slider replacing chunky Material3 track bars (seen in native Settings screenshot).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CairnSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val interactionSource = remember { MutableInteractionSource() }
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f))
        .coerceIn(0f, 1f)
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        steps = steps,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        colors = SliderDefaults.colors(
            thumbColor = style.primary,
            activeTrackColor = style.ember,
            inactiveTrackColor = style.lineStrong
        ),
        thumb = {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(style.surfaceRaised)
                    .border(2.5.dp, style.ember, CircleShape)
            )
        },
        track = {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            ) {
                drawRoundRect(
                    color = style.lineStrong,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                drawRoundRect(
                    color = style.ember,
                    topLeft = Offset.Zero,
                    size = Size(size.width * fraction, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
        }
    )
}

/**
 * Selectable flat button chip (rounded-lg, crisp border, zero capsule distortion).
 */
@Composable
fun CairnSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isEmberHighlight: Boolean = false
) {
    val style = LocalSanctuaryStyle.current
    val bg = when {
        selected && isEmberHighlight -> style.emberSoft
        selected -> style.primary
        else -> style.surfaceSunken
    }
    val fg = when {
        selected && isEmberHighlight -> style.emberText
        selected -> style.onPrimary
        else -> style.text2
    }
    val bd = when {
        selected && isEmberHighlight -> style.ember.copy(alpha = 0.5f)
        selected -> style.primary
        else -> style.line
    }
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(style.smallCorner))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = label
                if (selected) stateDescription = "Selected"
            },
        shape = RoundedCornerShape(style.smallCorner),
        color = bg,
        border = BorderStroke(1.dp, bd),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
