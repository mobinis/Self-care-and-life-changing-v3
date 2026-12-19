package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Handcrafted stacked-stone Cairn logo mark matching the web studio BrandMark.tsx:
 * three softly balanced river pebbles topped by a warm ember sunrise glint.
 * Uses semantic theme tokens exclusively (zero raw color literals).
 */
@Composable
fun CairnLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    description: String? = "Cairn mark"
) {
    val style = LocalSanctuaryStyle.current
    val safeSize = if (size < 16.dp) 16.dp else size
    val semanticsMod = if (description != null) {
        modifier.semantics { contentDescription = description }
    } else {
        modifier
    }

    Canvas(modifier = semanticsMod.size(safeSize)) {
        val sx = this.size.width / 28f
        val sy = this.size.height / 28f
        val scale = minOf(sx, sy)
        val offsetX = (this.size.width - 28f * scale) / 2f
        val offsetY = (this.size.height - 28f * scale) / 2f

        // Bottom river stone: x=4, y=18.5, w=20, h=6, rx=3
        drawRoundRect(
            color = style.text.copy(alpha = 0.92f),
            topLeft = Offset(offsetX + 4f * scale, offsetY + 18.5f * scale),
            size = Size(20f * scale, 6f * scale),
            cornerRadius = CornerRadius(3f * scale, 3f * scale)
        )
        // Middle river stone: x=7, y=12, w=14, h=5.5, rx=2.75
        drawRoundRect(
            color = style.catBody.copy(alpha = 0.88f),
            topLeft = Offset(offsetX + 7f * scale, offsetY + 12f * scale),
            size = Size(14f * scale, 5.5f * scale),
            cornerRadius = CornerRadius(2.75f * scale, 2.75f * scale)
        )
        // Top pebble: x=10, y=6.2, w=8, h=4.8, rx=2.4
        drawRoundRect(
            color = style.ember,
            topLeft = Offset(offsetX + 10f * scale, offsetY + 6.2f * scale),
            size = Size(8f * scale, 4.8f * scale),
            cornerRadius = CornerRadius(2.4f * scale, 2.4f * scale)
        )
        // Tiny sunrise glint: cx=14, cy=3.1, r=1.4
        drawCircle(
            color = style.ember.copy(alpha = 0.55f),
            radius = 1.4f * scale,
            center = Offset(offsetX + 14f * scale, offsetY + 3.1f * scale)
        )
    }
}

enum class CategoryTileSize { SM, MD }

fun categoryIconVector(canonicalOrRawCategory: String): ImageVector =
    when (canonicalOrRawCategory.trim().lowercase(java.util.Locale.ROOT)) {
        "deep-work", "work", "focus", "craft", "build" -> CairnIcons.Flame
        "health", "body", "fitness", "vitality", "workout" -> CairnIcons.Activity
        "food", "nutrition", "fuel", "hydration", "meals" -> CairnIcons.Utensils
        "learning", "learn", "study", "course", "books" -> CairnIcons.BookOpen
        "relationships", "people", "care", "social", "family" -> CairnIcons.Heart
        "rest", "recovery", "sleep", "calm", "faith", "urge", "mindfulness" -> CairnIcons.Moon
        "joy", "wins", "self_love", "self-love", "sun", "sunny", "gratitude", "kindness" -> CairnIcons.Sparkles
        else -> CairnIcons.Compass
    }

@Composable
fun CategoryGlyph(
    category: String,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color? = null,
    contentDescription: String? = null
) {
    val style = LocalSanctuaryStyle.current
    val resolvedTint = tint ?: style.categoryPalette(category).main
    Icon(
        imageVector = categoryIconVector(category),
        contentDescription = contentDescription,
        tint = resolvedTint,
        modifier = modifier.size(size)
    )
}

/**
 * Pastel category icon tile matching BrandMark.tsx CategoryIconTile:
 * soft background fill, 1dp pastel border, tinted Lucide icon or custom content slot.
 */
@Composable
fun CategoryIconTile(
    category: String,
    modifier: Modifier = Modifier,
    size: CategoryTileSize = CategoryTileSize.MD,
    content: (@Composable BoxScope.(tint: Color) -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val palette = style.categoryPalette(category)
    val dim = if (size == CategoryTileSize.SM) 32.dp else 36.dp
    val corner = if (size == CategoryTileSize.SM) 8.dp else 12.dp
    val iconSize = if (size == CategoryTileSize.SM) 14.dp else 16.dp

    Surface(
        modifier = modifier.size(dim),
        shape = RoundedCornerShape(corner),
        color = palette.soft,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (content != null) {
                content(palette.main)
            } else {
                CategoryGlyph(
                    category = palette.key,
                    size = iconSize,
                    tint = palette.main
                )
            }
        }
    }
}
