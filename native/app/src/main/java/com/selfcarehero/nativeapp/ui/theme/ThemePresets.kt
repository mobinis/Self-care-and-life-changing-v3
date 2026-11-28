package com.selfcarehero.nativeapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings

data class SanctuaryStyleConfig(
    val presetId: String = "ink_ember_default",
    val density: String = "comfortable",
    val borderRadiusFactor: Float = 1.0f,
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val accentColor: Color = InkEmberLightEmber,
    val warmSurface: Color = InkEmberLightSurface,
    val amberAccent: Color = InkEmberLightEmber,
    val cardPadding: Dp = 14.dp,
    val listSpacing: Dp = 10.dp
)

val LocalSanctuaryStyle = staticCompositionLocalOf { SanctuaryStyleConfig() }

fun normalizeStylePresetId(raw: String?): String {
    return when (raw?.trim()?.lowercase()) {
        "editorial_paper", "clean_minimal", "deep_editorial" -> "editorial_paper"
        "compact_grid", "compact_productivity" -> "compact_grid"
        else -> "ink_ember_default"
    }
}

fun HapticFeedback.performIfEnabled(enabled: Boolean, type: HapticFeedbackType = HapticFeedbackType.TextHandleMove) {
    if (enabled) performHapticFeedback(type)
}

fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    val cleaned = hex.trim().removePrefix("#")
    return try {
        when (cleaned.length) {
            6 -> Color(("FF$cleaned").toLong(16))
            8 -> Color(cleaned.toLong(16))
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

fun buildStyleConfig(
    settings: ThemePersonalizationSettings?,
    presetOverride: String?,
    isDark: Boolean
): SanctuaryStyleConfig {
    val rawPreset = settings?.activePreset ?: settings?.preset ?: presetOverride ?: "ink_ember_default"
    val preset = normalizeStylePresetId(rawPreset)
    val density = settings?.layoutDensity ?: settings?.density ?: if (preset == "compact_grid") "compact" else "comfortable"
    val radiusFactor = (settings?.borderRadiusFactor ?: when (preset) {
        "editorial_paper" -> 0.85
        "compact_grid" -> 0.65
        else -> 1.0
    }).toFloat().coerceIn(0.4f, 1.5f)

    val rawAccentHex = settings?.customAccentColor ?: settings?.accentColor
    // Upgrade untouched legacy Sage default (#87A96B / #3D7D62) cleanly to Ink & Ember
    val customAccent = if (rawAccentHex.equals("#87A96B", ignoreCase = true) || rawAccentHex.equals("#3D7D62", ignoreCase = true)) {
        null
    } else {
        parseHexColorOrNull(rawAccentHex)
    }
    val defaultEmber = if (isDark) InkEmberDarkEmber else InkEmberLightEmber

    val padding = if (density == "compact" || preset == "compact_grid") 10.dp else 14.dp
    val spacing = if (density == "compact" || preset == "compact_grid") 8.dp else 10.dp

    return SanctuaryStyleConfig(
        presetId = preset,
        density = density,
        borderRadiusFactor = radiusFactor,
        reducedMotion = settings?.reducedMotion == true,
        hapticsEnabled = settings?.enableHaptics ?: true,
        soundEnabled = settings?.soundTunePreference != "muted",
        accentColor = customAccent ?: defaultEmber,
        warmSurface = if (isDark) InkEmberDarkSurface else InkEmberLightSurface,
        amberAccent = customAccent ?: defaultEmber,
        cardPadding = padding,
        listSpacing = spacing
    )
}

fun buildColorSchemeForPreset(style: SanctuaryStyleConfig, isDark: Boolean): ColorScheme {
    val emberOrCustomAccent = style.accentColor
    val isCustomNonEmber = emberOrCustomAccent != InkEmberLightEmber && emberOrCustomAccent != InkEmberDarkEmber
    return if (isDark) {
        when (style.presetId) {
            "editorial_paper" -> darkColorScheme(
                primary = if (isCustomNonEmber) emberOrCustomAccent else InkEmberDarkPrimary,
                onPrimary = InkEmberDarkOnPrimary,
                primaryContainer = InkEmberDarkSunken,
                onPrimaryContainer = InkEmberDarkText,
                secondary = emberOrCustomAccent,
                onSecondary = InkEmberDarkOnPrimary,
                secondaryContainer = InkEmberDarkEmberSoft,
                onSecondaryContainer = InkEmberDarkEmberText,
                tertiary = InkEmberDarkOk,
                onTertiary = InkEmberDarkOnPrimary,
                background = InkEmberDarkBg,
                onBackground = InkEmberDarkText,
                surface = InkEmberDarkSurface,
                onSurface = InkEmberDarkText,
                surfaceVariant = InkEmberDarkSunken,
                onSurfaceVariant = InkEmberDarkText2,
                outline = InkEmberDarkLine,
                outlineVariant = InkEmberDarkLineStrong,
                error = InkEmberDarkDanger,
                onError = InkEmberDarkOnPrimary
            )
            "compact_grid" -> darkColorScheme(
                primary = if (isCustomNonEmber) emberOrCustomAccent else InkEmberDarkPrimary,
                onPrimary = InkEmberDarkOnPrimary,
                primaryContainer = InkEmberDarkSurfaceRaised,
                onPrimaryContainer = InkEmberDarkText,
                secondary = emberOrCustomAccent,
                onSecondary = InkEmberDarkOnPrimary,
                secondaryContainer = InkEmberDarkEmberSoft,
                onSecondaryContainer = InkEmberDarkEmberText,
                tertiary = InkEmberDarkOk,
                onTertiary = InkEmberDarkOnPrimary,
                background = InkEmberDarkBg,
                onBackground = InkEmberDarkText,
                surface = InkEmberDarkSurface,
                onSurface = InkEmberDarkText,
                surfaceVariant = InkEmberDarkSunken,
                onSurfaceVariant = InkEmberDarkText2,
                outline = InkEmberDarkLineStrong,
                outlineVariant = InkEmberDarkLine,
                error = InkEmberDarkDanger,
                onError = InkEmberDarkOnPrimary
            )
            else -> darkColorScheme(
                primary = if (isCustomNonEmber) emberOrCustomAccent else InkEmberDarkPrimary,
                onPrimary = InkEmberDarkOnPrimary,
                primaryContainer = InkEmberDarkSurfaceRaised,
                onPrimaryContainer = InkEmberDarkText,
                secondary = emberOrCustomAccent,
                onSecondary = InkEmberDarkOnPrimary,
                secondaryContainer = InkEmberDarkEmberSoft,
                onSecondaryContainer = InkEmberDarkEmberText,
                tertiary = InkEmberDarkOk,
                onTertiary = InkEmberDarkOnPrimary,
                background = InkEmberDarkBg,
                onBackground = InkEmberDarkText,
                surface = InkEmberDarkSurface,
                onSurface = InkEmberDarkText,
                surfaceVariant = InkEmberDarkSunken,
                onSurfaceVariant = InkEmberDarkText2,
                outline = InkEmberDarkLine,
                outlineVariant = InkEmberDarkLineStrong,
                error = InkEmberDarkDanger,
                onError = InkEmberDarkOnPrimary
            )
        }
    } else {
        when (style.presetId) {
            "editorial_paper" -> lightColorScheme(
                primary = if (isCustomNonEmber) emberOrCustomAccent else InkEmberLightPrimary,
                onPrimary = Color.White,
                primaryContainer = InkEmberLightSunken,
                onPrimaryContainer = InkEmberLightText,
                secondary = emberOrCustomAccent,
                onSecondary = Color.White,
                secondaryContainer = InkEmberLightEmberSoft,
                onSecondaryContainer = InkEmberLightEmberText,
                tertiary = InkEmberLightOk,
                onTertiary = Color.White,
                background = Color(0xFFFDFBF7),
                onBackground = InkEmberLightText,
                surface = InkEmberLightSurface,
                onSurface = InkEmberLightText,
                surfaceVariant = InkEmberLightSunken,
                onSurfaceVariant = InkEmberLightText2,
                outline = InkEmberLightLine,
                outlineVariant = InkEmberLightLineStrong,
                error = InkEmberLightDanger,
                onError = Color.White
            )
            "compact_grid" -> lightColorScheme(
                primary = if (isCustomNonEmber) emberOrCustomAccent else InkEmberLightPrimary,
                onPrimary = Color.White,
                primaryContainer = InkEmberLightSunken,
                onPrimaryContainer = InkEmberLightText,
                secondary = emberOrCustomAccent,
                onSecondary = Color.White,
                secondaryContainer = InkEmberLightEmberSoft,
                onSecondaryContainer = InkEmberLightEmberText,
                tertiary = InkEmberLightOk,
                onTertiary = Color.White,
                background = InkEmberLightBg,
                onBackground = InkEmberLightText,
                surface = InkEmberLightSurface,
                onSurface = InkEmberLightText,
                surfaceVariant = InkEmberLightSunken,
                onSurfaceVariant = InkEmberLightText2,
                outline = InkEmberLightLineStrong,
                outlineVariant = InkEmberLightLine,
                error = InkEmberLightDanger,
                onError = Color.White
            )
            else -> lightColorScheme(
                primary = if (isCustomNonEmber) emberOrCustomAccent else InkEmberLightPrimary,
                onPrimary = Color.White,
                primaryContainer = InkEmberLightSunken,
                onPrimaryContainer = InkEmberLightText,
                secondary = emberOrCustomAccent,
                onSecondary = Color.White,
                secondaryContainer = InkEmberLightEmberSoft,
                onSecondaryContainer = InkEmberLightEmberText,
                tertiary = InkEmberLightOk,
                onTertiary = Color.White,
                background = InkEmberLightBg,
                onBackground = InkEmberLightText,
                surface = InkEmberLightSurface,
                onSurface = InkEmberLightText,
                surfaceVariant = InkEmberLightSunken,
                onSurfaceVariant = InkEmberLightText2,
                outline = InkEmberLightLine,
                outlineVariant = InkEmberLightLineStrong,
                error = InkEmberLightDanger,
                onError = Color.White
            )
        }
    }
}

fun buildShapesForPreset(factor: Float): Shapes {
    val small = (8 * factor).dp
    val medium = (12 * factor).dp
    val large = (16 * factor).dp
    return Shapes(
        small = RoundedCornerShape(small),
        medium = RoundedCornerShape(medium),
        large = RoundedCornerShape(large)
    )
}

@Composable
fun ProvideSanctuaryStyle(
    style: SanctuaryStyleConfig,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalSanctuaryStyle provides style, content = content)
}
