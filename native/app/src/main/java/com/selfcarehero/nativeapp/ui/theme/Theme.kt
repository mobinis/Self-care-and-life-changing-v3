package com.selfcarehero.nativeapp.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings

private val SageSanctuaryLightColorScheme = lightColorScheme(
    primary = SageLightAc,
    onPrimary = Color.White,
    primaryContainer = SageLightAcs,
    onPrimaryContainer = SageLightInk,
    secondary = SageLightWarn,
    onSecondary = SageLightInk,
    secondaryContainer = SageLightWarnSurface,
    onSecondaryContainer = SageLightInkSecondary,
    tertiary = SageLightAc,
    onTertiary = Color.White,
    background = SageLightBg,
    onBackground = SageLightInk,
    surface = SageLightSf,
    onSurface = SageLightInk,
    surfaceVariant = SageLightAcs,
    onSurfaceVariant = SageLightInkSecondary,
    outline = SageLightLine,
    outlineVariant = SageLightLineStrong,
    error = SageLightDanger,
    onError = Color.White
)

private val SageSanctuaryDarkColorScheme = darkColorScheme(
    primary = SageDarkAc,
    onPrimary = Color.White,
    primaryContainer = SageDarkAcs,
    onPrimaryContainer = SageDarkInk,
    secondary = SageDarkWarn,
    onSecondary = SageDarkBg,
    secondaryContainer = SageDarkWarnSurface,
    onSecondaryContainer = SageDarkWarn,
    tertiary = SageDarkAc,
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

@Composable
fun SelfCareHeroNativeTheme(
    isDarkMode: Boolean = isSystemInDarkTheme(),
    themeSettings: ThemePersonalizationSettings? = null,
    presetOverride: String? = null,
    content: @Composable () -> Unit
) {
    val style = buildStyleConfig(themeSettings, presetOverride, isDarkMode)
    val colorScheme = buildColorSchemeForPreset(style, isDarkMode)
    val shapes = buildShapesForPreset(style.borderRadiusFactor)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDarkMode
                    isAppearanceLightNavigationBars = !isDarkMode
                }
            }
        }
    }

    ProvideSanctuaryStyle(style) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SageTypography,
            shapes = shapes,
            content = content
        )
    }
}
