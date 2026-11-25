package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.ui.theme.CairnEmberDark
import com.selfcarehero.nativeapp.ui.theme.CairnEmberLight
import com.selfcarehero.nativeapp.ui.theme.CairnInkLight
import com.selfcarehero.nativeapp.ui.theme.CairnPaperDarkInk

/**
 * Cairn three-stone route-marker emblem (docs/BRAND_CAIRN.md section 3).
 * Drawn strictly on the canonical 108x108 coordinate grid inside the 66dp safe circle.
 * Minimum display size: 16.dp. Solid shapes only; zero gradients, outlines, glow, or rotation.
 */
@Composable
fun CairnMark(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    emberTopStone: Boolean = false,
    isDark: Boolean = isSystemInDarkTheme(),
    description: String? = "Cairn mark"
) {
    val safeSize = if (size < 16.dp) 16.dp else size
    val stoneColor = if (isDark) CairnPaperDarkInk else CairnInkLight
    val topStoneColor = when {
        emberTopStone && isDark -> CairnEmberDark
        emberTopStone -> CairnEmberLight
        else -> stoneColor
    }

    val semanticsMod = if (description != null) {
        modifier.semantics { contentDescription = description }
    } else {
        modifier
    }

    Canvas(modifier = semanticsMod.size(safeSize)) {
        val scale = this.size.minDimension / 108f

        // Bottom stone: x 30..78 (w 48), y 62..76 (h 14), corner radius 7
        drawRoundRect(
            color = stoneColor,
            topLeft = Offset(30f * scale, 62f * scale),
            size = Size(48f * scale, 14f * scale),
            cornerRadius = CornerRadius(7f * scale, 7f * scale)
        )

        // Middle stone: x 34.5..70.5 (w 36), y 46..59 (h 13), corner radius 6.5
        drawRoundRect(
            color = stoneColor,
            topLeft = Offset(34.5f * scale, 46f * scale),
            size = Size(36f * scale, 13f * scale),
            cornerRadius = CornerRadius(6.5f * scale, 6.5f * scale)
        )

        // Top stone: x 44.5..66.5 (w 22), y 32..43 (h 11), corner radius 5.5
        drawRoundRect(
            color = topStoneColor,
            topLeft = Offset(44.5f * scale, 32f * scale),
            size = Size(22f * scale, 11f * scale),
            cornerRadius = CornerRadius(5.5f * scale, 5.5f * scale)
        )
    }
}
