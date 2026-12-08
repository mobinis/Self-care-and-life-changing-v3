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
    val isDark: Boolean = false,
    val accentColor: Color = InkEmberLightEmber,
    val warmSurface: Color = InkEmberLightSurface,
    val amberAccent: Color = InkEmberLightEmber,
    val cardPadding: Dp = 14.dp,
    val listSpacing: Dp = 10.dp,
    // Full Ink & Ember semantic tokens (react cleanly to Light / Dark / Custom Accent)
    val bg: Color = InkEmberLightBg,
    val surface: Color = InkEmberLightSurface,
    val surfaceRaised: Color = InkEmberLightSurfaceRaised,
    val surfaceSunken: Color = InkEmberLightSunken,
    val line: Color = InkEmberLightLine,
    val lineStrong: Color = InkEmberLightLineStrong,
    val outline: Color = InkEmberLightOutline,
    val text: Color = InkEmberLightText,
    val text2: Color = InkEmberLightText2,
    val text3: Color = InkEmberLightText3,
    val primary: Color = InkEmberLightPrimary,
    val onPrimary: Color = InkEmberLightOnPrimary,
    val ember: Color = InkEmberLightEmber,
    val onEmber: Color = InkEmberLightOnEmber,
    val emberText: Color = InkEmberLightEmberText,
    val emberSoft: Color = InkEmberLightEmberSoft,
    val ok: Color = InkEmberLightOk,
    val okSoft: Color = InkEmberLightOkSoft,
    val warn: Color = InkEmberLightWarn,
    val warnSoft: Color = InkEmberLightWarnSoft,
    val danger: Color = InkEmberLightDanger,
    val dangerSoft: Color = InkEmberLightDangerSoft,
    val catBody: Color = CatBodyLight,
    val catMind: Color = CatMindLight,
    val catWork: Color = CatWorkLight,
    val catLearn: Color = CatLearnLight,
    val catRest: Color = CatRestLight,
    val catPeople: Color = CatPeopleLight,
    val heat0: Color = HeatLight0,
    val heat1: Color = HeatLight1,
    val heat2: Color = HeatLight2,
    val heat3: Color = HeatLight3,
    val heat4: Color = HeatLight4
) {
    val cardCorner: Dp get() = (12f * borderRadiusFactor).dp
    val controlCorner: Dp get() = (10f * borderRadiusFactor).dp
    val smallCorner: Dp get() = (8f * borderRadiusFactor).dp
    fun heatColor(step: Int): Color = when (step.coerceIn(0, 4)) {
        0 -> heat0
        1 -> heat1
        2 -> heat2
        3 -> heat3
        else -> heat4
    }
}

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
    // Upgrade legacy Sage defaults to clean Ink & Ember
    val customAccent = if (rawAccentHex.equals("#87A96B", ignoreCase = true) || rawAccentHex.equals("#3D7D62", ignoreCase = true)) {
        null
    } else {
        parseHexColorOrNull(rawAccentHex)
    }

    val baseEmber = if (isDark) InkEmberDarkEmber else InkEmberLightEmber
    val resolvedAccent = customAccent ?: baseEmber
    val isCustomNonDefault = customAccent != null &&
        customAccent != InkEmberLightEmber &&
        customAccent != InkEmberDarkEmber

    val padding = if (density == "compact" || preset == "compact_grid") 10.dp else 14.dp
    val spacing = if (density == "compact" || preset == "compact_grid") 8.dp else 10.dp

    return if (isDark) {
        val resolvedPrimary = if (isCustomNonDefault && customAccent != InkEmberLightPrimary) {
            resolvedAccent
        } else {
            InkEmberDarkPrimary
        }
        SanctuaryStyleConfig(
            presetId = preset,
            density = density,
            borderRadiusFactor = radiusFactor,
            reducedMotion = settings?.reducedMotion == true,
            hapticsEnabled = settings?.enableHaptics ?: true,
            soundEnabled = settings?.soundTunePreference != "muted",
            isDark = true,
            accentColor = resolvedAccent,
            warmSurface = InkEmberDarkSurface,
            amberAccent = if (isCustomNonDefault) resolvedAccent else InkEmberDarkEmberText,
            cardPadding = padding,
            listSpacing = spacing,
            bg = InkEmberDarkBg,
            surface = InkEmberDarkSurface,
            surfaceRaised = InkEmberDarkSurfaceRaised,
            surfaceSunken = InkEmberDarkSunken,
            line = if (preset == "compact_grid") InkEmberDarkLineStrong else InkEmberDarkLine,
            lineStrong = InkEmberDarkLineStrong,
            outline = InkEmberDarkOutline,
            text = InkEmberDarkText,
            text2 = InkEmberDarkText2,
            text3 = InkEmberDarkText3,
            primary = resolvedPrimary,
            onPrimary = InkEmberDarkOnPrimary,
            ember = if (isCustomNonDefault) resolvedAccent else InkEmberDarkEmber,
            onEmber = InkEmberDarkOnEmber,
            emberText = if (isCustomNonDefault) resolvedAccent else InkEmberDarkEmberText,
            emberSoft = InkEmberDarkEmberSoft,
            ok = InkEmberDarkOk,
            okSoft = InkEmberDarkOkSoft,
            warn = InkEmberDarkWarn,
            warnSoft = InkEmberDarkWarnSoft,
            danger = InkEmberDarkDanger,
            dangerSoft = InkEmberDarkDangerSoft,
            catBody = CatBodyDark,
            catMind = CatMindDark,
            catWork = CatWorkDark,
            catLearn = CatLearnDark,
            catRest = CatRestDark,
            catPeople = CatPeopleDark,
            heat0 = HeatDark0,
            heat1 = HeatDark1,
            heat2 = HeatDark2,
            heat3 = HeatDark3,
            heat4 = HeatDark4
        )
    } else {
        val resolvedPrimary = if (isCustomNonDefault) resolvedAccent else InkEmberLightPrimary
        SanctuaryStyleConfig(
            presetId = preset,
            density = density,
            borderRadiusFactor = radiusFactor,
            reducedMotion = settings?.reducedMotion == true,
            hapticsEnabled = settings?.enableHaptics ?: true,
            soundEnabled = settings?.soundTunePreference != "muted",
            isDark = false,
            accentColor = resolvedAccent,
            warmSurface = InkEmberLightSurface,
            amberAccent = if (isCustomNonDefault) resolvedAccent else InkEmberLightEmberText,
            cardPadding = padding,
            listSpacing = spacing,
            bg = if (preset == "editorial_paper") EditorialLightBg else InkEmberLightBg,
            surface = InkEmberLightSurface,
            surfaceRaised = InkEmberLightSurfaceRaised,
            surfaceSunken = InkEmberLightSunken,
            line = if (preset == "compact_grid") InkEmberLightLineStrong else InkEmberLightLine,
            lineStrong = InkEmberLightLineStrong,
            outline = InkEmberLightOutline,
            text = InkEmberLightText,
            text2 = InkEmberLightText2,
            text3 = InkEmberLightText3,
            primary = resolvedPrimary,
            onPrimary = InkEmberLightOnPrimary,
            ember = resolvedAccent,
            onEmber = InkEmberLightOnEmber,
            emberText = if (isCustomNonDefault) resolvedAccent else InkEmberLightEmberText,
            emberSoft = InkEmberLightEmberSoft,
            ok = InkEmberLightOk,
            okSoft = InkEmberLightOkSoft,
            warn = InkEmberLightWarn,
            warnSoft = InkEmberLightWarnSoft,
            danger = InkEmberLightDanger,
            dangerSoft = InkEmberLightDangerSoft,
            catBody = CatBodyLight,
            catMind = CatMindLight,
            catWork = CatWorkLight,
            catLearn = CatLearnLight,
            catRest = CatRestLight,
            catPeople = CatPeopleLight,
            heat0 = HeatLight0,
            heat1 = HeatLight1,
            heat2 = HeatLight2,
            heat3 = HeatLight3,
            heat4 = HeatLight4
        )
    }
}

fun buildColorSchemeForPreset(style: SanctuaryStyleConfig, isDark: Boolean): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = style.primary,
            onPrimary = style.onPrimary,
            primaryContainer = style.surfaceRaised,
            onPrimaryContainer = style.text,
            secondary = style.ember,
            onSecondary = style.onEmber,
            secondaryContainer = style.emberSoft,
            onSecondaryContainer = style.emberText,
            tertiary = style.ok,
            onTertiary = style.onPrimary,
            background = style.bg,
            onBackground = style.text,
            surface = style.surface,
            onSurface = style.text,
            surfaceVariant = style.surfaceSunken,
            onSurfaceVariant = style.text2,
            surfaceContainerLowest = style.bg,
            surfaceContainerLow = style.surfaceSunken,
            surfaceContainer = style.surface,
            surfaceContainerHigh = style.surfaceRaised,
            surfaceContainerHighest = style.surfaceRaised,
            outline = style.line,
            outlineVariant = style.lineStrong,
            error = style.danger,
            onError = style.onPrimary,
            errorContainer = style.dangerSoft,
            onErrorContainer = style.danger
        )
    } else {
        lightColorScheme(
            primary = style.primary,
            onPrimary = style.onPrimary,
            primaryContainer = style.surfaceSunken,
            onPrimaryContainer = style.text,
            secondary = style.ember,
            onSecondary = style.onEmber,
            secondaryContainer = style.emberSoft,
            onSecondaryContainer = style.emberText,
            tertiary = style.ok,
            onTertiary = style.onPrimary,
            background = style.bg,
            onBackground = style.text,
            surface = style.surface,
            onSurface = style.text,
            surfaceVariant = style.surfaceSunken,
            onSurfaceVariant = style.text2,
            surfaceContainerLowest = style.bg,
            surfaceContainerLow = style.surfaceSunken,
            surfaceContainer = style.surface,
            surfaceContainerHigh = style.surfaceRaised,
            surfaceContainerHighest = style.surfaceRaised,
            outline = style.line,
            outlineVariant = style.lineStrong,
            error = style.danger,
            onError = style.onPrimary,
            errorContainer = style.dangerSoft,
            onErrorContainer = style.danger
        )
    }
}

fun buildShapesForPreset(factor: Float): Shapes {
    val small = (8 * factor).dp
    val medium = (12 * factor).dp
    val large = (14 * factor).dp
    return Shapes(
        extraSmall = RoundedCornerShape((6 * factor).dp),
        small = RoundedCornerShape(small),
        medium = RoundedCornerShape(medium),
        large = RoundedCornerShape(large),
        extraLarge = RoundedCornerShape((16 * factor).dp)
    )
}

@Composable
fun ProvideSanctuaryStyle(
    style: SanctuaryStyleConfig,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalSanctuaryStyle provides style, content = content)
}
