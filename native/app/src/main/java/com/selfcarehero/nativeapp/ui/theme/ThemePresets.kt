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
    val presetId: String = "modern_glass",
    val density: String = "comfortable",
    val borderRadiusFactor: Float = 1.0f,
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val accentColor: Color = SageLightAc,
    val warmSurface: Color = CairnWarmSurfaceLight,
    val amberAccent: Color = SageLightWarn,
    val cardPadding: Dp = 14.dp,
    val listSpacing: Dp = 10.dp
)

val LocalSanctuaryStyle = staticCompositionLocalOf { SanctuaryStyleConfig() }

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
    val preset = (settings?.activePreset ?: settings?.preset ?: presetOverride ?: "modern_glass")
    val density = settings?.layoutDensity ?: settings?.density ?: if (preset == "compact_productivity") "compact" else "comfortable"
    val radiusFactor = (settings?.borderRadiusFactor ?: when (preset) {
        "clean_minimal" -> 0.75
        "compact_productivity" -> 0.65
        "material_sanctuary" -> 1.15
        "deep_editorial" -> 0.85
        else -> 1.0
    }).toFloat().coerceIn(0.4f, 1.5f)

    val customAccent = parseHexColorOrNull(settings?.customAccentColor ?: settings?.accentColor)
    val defaultAccent = when (preset) {
        "deep_editorial" -> if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
        "material_sanctuary" -> if (isDark) Color(0xFF52B788) else Color(0xFF1B4332)
        "compact_productivity" -> if (isDark) Color(0xFF34D399) else Color(0xFF047857)
        "clean_minimal" -> if (isDark) Color(0xFF94A3B8) else Color(0xFF334155)
        else -> if (isDark) SageDarkAc else SageLightAc
    }

    val padding = if (density == "compact") 10.dp else 14.dp
    val spacing = if (density == "compact") 7.dp else 10.dp

    return SanctuaryStyleConfig(
        presetId = preset,
        density = density,
        borderRadiusFactor = radiusFactor,
        reducedMotion = settings?.reducedMotion == true,
        hapticsEnabled = settings?.enableHaptics ?: true,
        soundEnabled = settings?.soundTunePreference != "muted",
        accentColor = customAccent ?: defaultAccent,
        warmSurface = if (isDark) CairnWarmSurfaceDark else CairnWarmSurfaceLight,
        amberAccent = if (isDark) SageDarkWarn else CairnAmberAccentLight,
        cardPadding = padding,
        listSpacing = spacing
    )
}

fun buildColorSchemeForPreset(style: SanctuaryStyleConfig, isDark: Boolean): ColorScheme {
    val accent = style.accentColor
    return if (isDark) {
        when (style.presetId) {
            "deep_editorial" -> darkColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = Color(0xFF1E293B),
                onPrimaryContainer = Color(0xFFE2E8F0),
                secondary = SageDarkWarn,
                onSecondary = Color.Black,
                secondaryContainer = SageDarkWarnSurface,
                onSecondaryContainer = SageDarkWarn,
                background = Color(0xFF0B1120),
                onBackground = Color(0xFFF1F5F9),
                surface = Color(0xFF111827),
                onSurface = Color(0xFFF1F5F9),
                surfaceVariant = Color(0xFF1E293B),
                onSurfaceVariant = Color(0xFF94A3B8),
                outline = Color(0xFF334155),
                error = SageDarkDanger,
                onError = Color.White
            )
            "clean_minimal" -> darkColorScheme(
                primary = accent,
                onPrimary = Color.Black,
                primaryContainer = Color(0xFF27272A),
                onPrimaryContainer = Color(0xFFFAFAFA),
                secondary = SageDarkWarn,
                onSecondary = Color.Black,
                secondaryContainer = SageDarkWarnSurface,
                onSecondaryContainer = SageDarkWarn,
                background = Color(0xFF09090B),
                onBackground = Color(0xFFFAFAFA),
                surface = Color(0xFF18181B),
                onSurface = Color(0xFFFAFAFA),
                surfaceVariant = Color(0xFF27272A),
                onSurfaceVariant = Color(0xFFA1A1AA),
                outline = Color(0xFF3F3F46),
                error = SageDarkDanger,
                onError = Color.White
            )
            else -> darkColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = SageDarkAcs,
                onPrimaryContainer = SageDarkInk,
                secondary = SageDarkWarn,
                onSecondary = SageDarkBg,
                secondaryContainer = SageDarkWarnSurface,
                onSecondaryContainer = SageDarkWarn,
                tertiary = Color(0xFF8B5CF6),
                onTertiary = Color.White,
                background = SageDarkBg,
                onBackground = SageDarkInk,
                surface = SageDarkSf,
                onSurface = SageDarkInk,
                surfaceVariant = SageDarkSfElevated,
                onSurfaceVariant = SageDarkInkSecondary,
                outline = SageDarkLine,
                outlineVariant = SageDarkLineStrong,
                error = SageDarkDanger,
                onError = Color.White
            )
        }
    } else {
        when (style.presetId) {
            "deep_editorial" -> lightColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFDBEAFE),
                onPrimaryContainer = Color(0xFF1E3A8A),
                secondary = Color(0xFFD9822B),
                onSecondary = Color.White,
                secondaryContainer = SageLightWarnSurface,
                onSecondaryContainer = Color(0xFF78350F),
                background = Color(0xFFFDFBF7),
                onBackground = Color(0xFF0F172A),
                surface = Color.White,
                onSurface = Color(0xFF0F172A),
                surfaceVariant = Color(0xFFF1F5F9),
                onSurfaceVariant = Color(0xFF475569),
                outline = Color(0xFFE2E8F0),
                error = SageLightDanger,
                onError = Color.White
            )
            "clean_minimal" -> lightColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFF1F5F9),
                onPrimaryContainer = Color(0xFF0F172A),
                secondary = Color(0xFFD9822B),
                onSecondary = Color.White,
                secondaryContainer = SageLightWarnSurface,
                onSecondaryContainer = Color(0xFF78350F),
                background = Color(0xFFFAFAFA),
                onBackground = Color(0xFF18181B),
                surface = Color.White,
                onSurface = Color(0xFF18181B),
                surfaceVariant = Color(0xFFF4F4F5),
                onSurfaceVariant = Color(0xFF52525B),
                outline = Color(0xFFE4E4E7),
                error = SageLightDanger,
                onError = Color.White
            )
            else -> lightColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = SageLightAcs,
                onPrimaryContainer = SageLightInk,
                secondary = SageLightWarn,
                onSecondary = SageLightInk,
                secondaryContainer = SageLightWarnSurface,
                onSecondaryContainer = SageLightInkSecondary,
                tertiary = Color(0xFF7C3AED),
                onTertiary = Color.White,
                background = SageLightBg,
                onBackground = SageLightInk,
                surface = SageLightSf,
                onSurface = SageLightInk,
                surfaceVariant = CairnWarmSurfaceLight,
                onSurfaceVariant = SageLightInkSecondary,
                outline = SageLightLine,
                outlineVariant = SageLightLineStrong,
                error = SageLightDanger,
                onError = Color.White
            )
        }
    }
}

fun buildShapesForPreset(factor: Float): Shapes {
    val small = (8 * factor).dp
    val medium = (14 * factor).dp
    val large = (20 * factor).dp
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
