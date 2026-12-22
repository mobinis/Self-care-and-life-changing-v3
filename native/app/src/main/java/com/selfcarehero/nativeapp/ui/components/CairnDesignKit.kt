package com.selfcarehero.nativeapp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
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
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.text2,
            modifier = Modifier.semantics { heading() }
        )
        if (trailingActionLabel != null && onTrailingAction != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable(role = Role.Button, onClick = onTrailingAction)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = trailingActionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = style.emberText
                )
            }
        }
    }
}

/**
 * Warm, human-friendly section header with semantic pastel icon tile, display title, optional subtitle,
 * and accessible 48dp trailing CTA. Replaces shouty monospace kickers in primary UI cards.
 */
@Composable
fun CairnSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    categoryKey: String? = null,
    icon: ImageVector? = null,
    badgeText: String? = null,
    trailingActionLabel: String? = null,
    onTrailingAction: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val pal = categoryKey?.let { style.categoryPalette(it) }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (categoryKey != null) {
                CategoryIconTile(category = categoryKey, size = CategoryTileSize.SM) { tint ->
                    Icon(
                        imageVector = icon ?: categoryIconVector(categoryKey),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                }
            } else if (icon != null) {
                Surface(
                    shape = RoundedCornerShape(style.smallCorner),
                    color = style.emberSoft,
                    border = BorderStroke(1.dp, style.ember.copy(alpha = 0.35f)),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = style.emberText, modifier = Modifier.size(15.dp))
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = style.displayFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (!badgeText.isNullOrBlank()) {
                        CairnTagBadge(
                            text = badgeText,
                            tint = pal?.ink ?: style.emberText,
                            background = pal?.soft ?: style.emberSoft,
                            border = pal?.border ?: style.ember.copy(alpha = 0.35f)
                        )
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailingActionLabel != null && onTrailingAction != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable(role = Role.Button, onClick = onTrailingAction)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = trailingActionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = pal?.main ?: style.emberText
                )
            }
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
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

data class CairnDomainTabItem<T>(
    val value: T,
    val label: String,
    val categoryKey: String = "systems",
    val icon: ImageVector? = null,
    val badgeCount: Int? = null
)

/**
 * Primary color-coded horizontal tab bar for organizing complex screens into tidy domain pillars.
 * Single-row LazyRow with pastel category highlight, icon, label, optional badge counter, and 48dp targets.
 */
@Composable
fun <T> CairnDomainTabStrip(
    items: List<CairnDomainTabItem<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items, key = { it.label + "_" + it.value.toString() }) { tab ->
            val active = tab.value == selectedValue
            val pal = style.categoryPalette(tab.categoryKey)
            val bg = if (active) pal.soft else style.surface
            val border = if (active) pal.main else style.line
            val fg = if (active) pal.ink else style.text2
            val iconTint = if (active) pal.main else style.text3
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.controlCorner))
                    .clickable(role = Role.Tab) { onSelect(tab.value) }
                    .semantics {
                        role = Role.Tab
                        selected = active
                        contentDescription = if (tab.badgeCount != null && tab.badgeCount > 0) {
                            "${tab.label} (${tab.badgeCount})"
                        } else {
                            tab.label
                        }
                        if (active) stateDescription = "Selected"
                    },
                shape = RoundedCornerShape(style.controlCorner),
                color = bg,
                border = BorderStroke(if (active) 1.5.dp else 1.dp, border),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (tab.icon != null) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) style.surface.copy(alpha = 0.85f) else pal.soft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = if (active) pal.main else iconTint,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(pal.main.copy(alpha = if (active) 1f else 0.55f))
                        )
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tab.badgeCount != null && tab.badgeCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (active) pal.main else style.surfaceSunken,
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                text = "${tab.badgeCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) style.onEmber else style.text2,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lightweight secondary sub-tab bar with crisp bottom accent underline so nested sub-tabs never look like
 * sprawling walls of primary buttons.
 */
@Composable
fun <T> CairnSubTabBar(
    items: List<CairnDomainTabItem<T>>,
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
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(items, key = { it.label + "_" + it.value.toString() }) { tab ->
                val active = tab.value == selectedValue
                val pal = style.categoryPalette(tab.categoryKey)
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .clickable(role = Role.Tab) { onSelect(tab.value) }
                        .semantics {
                            role = Role.Tab
                            selected = active
                            contentDescription = tab.label
                            if (active) stateDescription = "Selected"
                        },
                    shape = RoundedCornerShape(style.smallCorner),
                    color = if (active) style.surface else Color.Transparent,
                    border = if (active) BorderStroke(1.dp, pal.border) else null,
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (tab.icon != null) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (active) pal.main else style.text3,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = if (tab.badgeCount != null && tab.badgeCount > 0) {
                                    "${tab.label} (${tab.badgeCount})"
                                } else {
                                    tab.label
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) pal.ink else style.text2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(if (active) 24.dp else 0.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(if (active) pal.main else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pastel KPI metric pill for cute color-coded summary rows without heavy nested boxes.
 */
@Composable
fun CairnStatPill(
    label: String,
    value: String,
    categoryKey: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(style.controlCorner),
        color = pal.soft,
        border = BorderStroke(1.dp, pal.border),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = pal.main, modifier = Modifier.size(15.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = CairnMonoFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = pal.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = pal.ink.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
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
 * Selectable flat button chip (rounded-lg, crisp border, optional semantic pastel category tint, 48dp target).
 */
@Composable
fun CairnSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isEmberHighlight: Boolean = false,
    categoryKey: String? = null
) {
    val style = LocalSanctuaryStyle.current
    val pal = categoryKey?.let { style.categoryPalette(it) }
    val bg = when {
        selected && pal != null -> pal.soft
        selected && isEmberHighlight -> style.emberSoft
        selected -> style.primary
        pal != null -> pal.soft.copy(alpha = 0.42f)
        else -> style.surfaceSunken
    }
    val fg = when {
        selected && pal != null -> pal.ink
        selected && isEmberHighlight -> style.emberText
        selected -> style.onPrimary
        pal != null -> pal.ink
        else -> style.text2
    }
    val bd = when {
        selected && pal != null -> pal.main
        selected && isEmberHighlight -> style.ember.copy(alpha = 0.5f)
        selected -> style.primary
        pal != null -> pal.border
        else -> style.line
    }
    val iconTint = when {
        pal != null -> pal.main
        else -> fg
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
        border = BorderStroke(if (selected && pal != null) 1.5.dp else 1.dp, bd),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun lifeRealmCategoryKey(realmId: String): String = when (realmId.trim().lowercase(java.util.Locale.ROOT)) {
    "body_vitals" -> "health"
    "food_nutrition" -> "joy"
    "people_family" -> "relationships"
    "work_craft" -> "deep-work"
    "skills_mastery", "knowledge_ideas" -> "learning"
    "mind_stillness", "media_culture" -> "rest"
    else -> "systems"
}

fun lifeRealmIcon(realmId: String): ImageVector = when (realmId.trim().lowercase(java.util.Locale.ROOT)) {
    "body_vitals" -> CairnIcons.Activity
    "food_nutrition" -> CairnIcons.Utensils
    "money_assets" -> CairnIcons.Coins
    "home_maintenance" -> CairnIcons.Hammer
    "docs_admin" -> CairnIcons.FileText
    "people_family" -> CairnIcons.Heart
    "work_craft" -> CairnIcons.Flame
    "skills_mastery" -> CairnIcons.Target
    "knowledge_ideas" -> CairnIcons.BookOpen
    "gear_inventory" -> CairnIcons.Wrench
    "media_culture" -> CairnIcons.Sparkles
    "mind_stillness" -> CairnIcons.Moon
    else -> CairnIcons.Compass
}

// =============================================================================
// Phase 1 — Warm Organic Editorial Semantic Components
// Caller-placeable roots, explicit slots, zero nested card clutter, 48dp targets
// =============================================================================

/**
 * Quiet hairline divider used to separate editorial list rows and sections
 * instead of wrapping every item inside nested bordered boxes.
 */
@Composable
fun CairnEditorialDivider(
    modifier: Modifier = Modifier,
    color: Color? = null
) {
    val style = LocalSanctuaryStyle.current
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = style.borderWidth,
        color = color ?: style.line
    )
}

/**
 * Flat, calm editorial list row with optional leading/trailing slots and 48dp min touch height.
 */
@Composable
fun CairnListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val rowModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = rowModifier.padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (leading != null) {
                leading()
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = style.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
        if (showDivider) {
            CairnEditorialDivider()
        }
    }
}

/**
 * Calm, non-judgmental empty state with optional semantic icon and action slot.
 */
@Composable
fun CairnEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = CairnIcons.Compass,
    categoryKey: String = "rest",
    action: (@Composable () -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surfaceSunken.copy(alpha = 0.72f),
        border = BorderStroke(style.borderWidth, style.line),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(style.controlCorner))
                    .background(pal.soft)
                    .border(1.dp, pal.border, RoundedCornerShape(style.controlCorner)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = pal.main,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = style.displayFontFamily),
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = style.text2
            )
            if (action != null) {
                Spacer(Modifier.height(4.dp))
                action()
            }
        }
    }
}

/**
 * Quiet slim horizontal progress track respecting reducedMotion preferences.
 */
@Composable
fun CairnProgressTrack(
    progress: Float,
    modifier: Modifier = Modifier,
    categoryKey: String = "health",
    height: Dp = 6.dp,
    trackColor: Color? = null,
    indicatorColor: Color? = null,
    contentDescriptionText: String? = null
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    val target = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = if (style.reducedMotion) snap() else tween(durationMillis = style.effectiveMotionMediumMs),
        label = "cairn-progress-track"
    )
    val activeFill = indicatorColor ?: pal.main
    val bgTrack = trackColor ?: style.surfaceSunken
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics {
                if (!contentDescriptionText.isNullOrBlank()) {
                    contentDescription = contentDescriptionText
                }
            }
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = bgTrack, size = size, cornerRadius = radius)
        if (animated > 0.001f) {
            drawRoundRect(
                color = activeFill,
                size = Size(width = size.width * animated, height = size.height),
                cornerRadius = radius
            )
        }
    }
}

enum class CairnStatusTone { NEUTRAL, PLANNED, ACTIVE, COMPLETED, WARN, DANGER }

/**
 * Compact semantic status dot paired with concise text label (never relies on color alone).
 */
@Composable
fun CairnStatusDot(
    label: String,
    tone: CairnStatusTone,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val (dotColor, textColor) = when (tone) {
        CairnStatusTone.NEUTRAL -> style.text3 to style.text2
        CairnStatusTone.PLANNED -> style.catMind to style.text2
        CairnStatusTone.ACTIVE -> style.terracotta to style.emberText
        CairnStatusTone.COMPLETED -> style.sage to style.ok
        CairnStatusTone.WARN -> style.warn to style.warn
        CairnStatusTone.DANGER -> style.danger to style.danger
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Warm paper search input field with clear action and consistent 48dp minimum touch targets.
 */
@Composable
fun CairnSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = style.text3
            )
        },
        leadingIcon = {
            Icon(
                imageVector = CairnIcons.Search,
                contentDescription = null,
                tint = style.text2,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = CairnIcons.X,
                        contentDescription = "Clear search",
                        tint = style.text2,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            null
        },
        shape = RoundedCornerShape(style.controlCorner),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = style.sage,
            unfocusedBorderColor = style.line,
            focusedContainerColor = style.surface,
            unfocusedContainerColor = style.surfaceSunken,
            focusedTextColor = style.text,
            unfocusedTextColor = style.text,
            cursorColor = style.emberText
        ),
        textStyle = MaterialTheme.typography.bodyMedium,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    )
}

/**
 * Distinct left-accent-rail surface for chronological timeline blocks so schedules
 * read structurally like an editorial timeline instead of generic stacked dashboard cards.
 */
@Composable
fun CairnTimelineBlockSurface(
    categoryKey: String,
    modifier: Modifier = Modifier,
    isActiveNow: Boolean = false,
    isCompleted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    val railColor = when {
        isActiveNow -> style.terracotta
        isCompleted -> style.sage
        else -> pal.main
    }
    val containerColor = when {
        isActiveNow -> style.emberSoft.copy(alpha = 0.72f)
        isCompleted -> style.surfaceSunken.copy(alpha = 0.75f)
        else -> style.surface
    }
    val borderColor = if (isActiveNow) style.terracotta else style.line
    val clickableModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.controlCorner))
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.controlCorner))
    }
    Surface(
        modifier = clickableModifier,
        shape = RoundedCornerShape(style.controlCorner),
        color = containerColor,
        border = BorderStroke(if (isActiveNow) 1.5.dp else style.borderWidth, borderColor),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .heightIn(min = 48.dp)
                    .background(railColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = content
            )
        }
    }
}


