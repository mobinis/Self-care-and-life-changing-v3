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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings
import com.selfcarehero.nativeapp.plugins.PluginAppearanceAndMediaEngine
import com.selfcarehero.nativeapp.plugins.PluginFontPack
import com.selfcarehero.nativeapp.plugins.PluginThemePack

data class CategoryColorSet(
    val key: String,
    val label: String,
    val shortLabel: String,
    val main: Color,
    val soft: Color,
    val border: Color,
    val ink: Color
)

data class SanctuaryStyleConfig(
    val presetId: String = "ink_ember_default",
    val density: String = "comfortable",
    val borderRadiusFactor: Float = 1.0f,
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val fontFamilyPreset: String = "warm_editorial",
    val fontScaleFactor: Float = 1.0f,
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
    val catBodySoft: Color = CatBodySoftLight,
    val catBodyBorder: Color = CatBodyBorderLight,
    val catBodyInk: Color = CatBodyInkLight,
    val catMind: Color = CatMindLight,
    val catMindSoft: Color = CatMindSoftLight,
    val catMindBorder: Color = CatMindBorderLight,
    val catMindInk: Color = CatMindInkLight,
    val catWork: Color = CatWorkLight,
    val catWorkSoft: Color = CatWorkSoftLight,
    val catWorkBorder: Color = CatWorkBorderLight,
    val catWorkInk: Color = CatWorkInkLight,
    val catLearn: Color = CatLearnLight,
    val catLearnSoft: Color = CatLearnSoftLight,
    val catLearnBorder: Color = CatLearnBorderLight,
    val catLearnInk: Color = CatLearnInkLight,
    val catRest: Color = CatRestLight,
    val catRestSoft: Color = CatRestSoftLight,
    val catRestBorder: Color = CatRestBorderLight,
    val catRestInk: Color = CatRestInkLight,
    val catPeople: Color = CatPeopleLight,
    val catPeopleSoft: Color = CatPeopleSoftLight,
    val catPeopleBorder: Color = CatPeopleBorderLight,
    val catPeopleInk: Color = CatPeopleInkLight,
    val catJoy: Color = CatJoyLight,
    val catJoySoft: Color = CatJoySoftLight,
    val catJoyBorder: Color = CatJoyBorderLight,
    val catJoyInk: Color = CatJoyInkLight,
    val heat0: Color = HeatLight0,
    val heat1: Color = HeatLight1,
    val heat2: Color = HeatLight2,
    val heat3: Color = HeatLight3,
    val heat4: Color = HeatLight4,
    val skyDawn: Color = SkyHorizonDawnLight,
    val skyPeak: Color = SkyHorizonPeakLight,
    val skyFlow: Color = SkyHorizonFlowLight,
    val skyDip: Color = SkyHorizonDipLight,
    val skyDusk: Color = SkyHorizonDuskLight,
    val skyNight: Color = SkyHorizonNightLight,
    // Editorial Design System Tokens (Phase 1)
    val sage: Color = CairnSageLight,
    val softGreen: Color = CairnSoftGreenLight,
    val terracotta: Color = CairnTerracottaLight,
    val butter: Color = CairnButterYellowLight,
    val butterSoft: Color = CairnButterSoftLight,
    val info: Color = InkEmberLightInfo,
    val infoSoft: Color = InkEmberLightInfoSoft,
    val focus: Color = InkEmberLightFocus,
    val selection: Color = InkEmberLightSelection,
    val selectionSoft: Color = InkEmberLightSelectionSoft,
    val canopy: Color = InkEmberLightCanopy,
    val canopySoft: Color = InkEmberLightCanopySoft,
    val sectionGap: Dp = 20.dp,
    val itemGap: Dp = 10.dp,
    val screenHorizontalPadding: Dp = 16.dp,
    val borderWidth: Dp = 1.dp,
    val motionShortMs: Int = 160,
    val motionMediumMs: Int = 260
) {
    val cardCorner: Dp get() = (14f * borderRadiusFactor).dp
    val controlCorner: Dp get() = (10f * borderRadiusFactor).dp
    val smallCorner: Dp get() = (8f * borderRadiusFactor).dp
    val sheetCorner: Dp get() = (20f * borderRadiusFactor).dp
    val effectiveMotionShortMs: Int get() = if (reducedMotion) 0 else motionShortMs
    val effectiveMotionMediumMs: Int get() = if (reducedMotion) 0 else motionMediumMs
    val displayFontFamily: FontFamily get() = resolveFontPresetMeta(fontFamilyPreset).displayFamily
    fun heatColor(step: Int): Color = when (step.coerceIn(0, 4)) {
        0 -> heat0
        1 -> heat1
        2 -> heat2
        3 -> heat3
        else -> heat4
    }
    fun canonicalCategoryKey(categoryId: String): String = when (categoryId.trim().lowercase()) {
        "deep-work", "work", "focus", "craft", "build" -> "deep-work"
        "learning", "learn", "study", "course", "books" -> "learning"
        "health", "body", "fitness", "vitality", "workout" -> "health"
        "relationships", "people", "care", "social", "family" -> "relationships"
        "joy", "wins", "self_love", "self-love", "sun", "sunny", "gratitude", "kindness" -> "joy"
        "rest", "recovery", "sleep", "calm", "faith" -> "rest"
        else -> "systems"
    }
    fun categoryPalette(categoryId: String): CategoryColorSet = when (canonicalCategoryKey(categoryId)) {
        "deep-work" -> CategoryColorSet("deep-work", "Deep Craft", "Craft", catWork, catWorkSoft, catWorkBorder, catWorkInk)
        "learning" -> CategoryColorSet("learning", "Learning", "Learn", catLearn, catLearnSoft, catLearnBorder, catLearnInk)
        "health" -> CategoryColorSet("health", "Vitality", "Vitality", catBody, catBodySoft, catBodyBorder, catBodyInk)
        "relationships" -> CategoryColorSet("relationships", "Care", "Care", catPeople, catPeopleSoft, catPeopleBorder, catPeopleInk)
        "joy" -> CategoryColorSet("joy", "Joy & Wins", "Joy", catJoy, catJoySoft, catJoyBorder, catJoyInk)
        "rest" -> CategoryColorSet("rest", "Rest", "Rest", catRest, catRestSoft, catRestBorder, catRestInk)
        else -> CategoryColorSet("systems", "Systems", "Systems", catMind, catMindSoft, catMindBorder, catMindInk)
    }
}

val LocalSanctuaryStyle = staticCompositionLocalOf { SanctuaryStyleConfig() }

private val DEFAULT_AND_LEGACY_ACCENT_HEXES = setOf(
    "#151515",
    "#E4572E",
    "#B33F1C",
    "#FF7A45",
    "#87A96B",
    "#3D7D62",
    "#4A6B53"
)

fun isDefaultOrLegacyAccentHex(hex: String?): Boolean {
    val normalized = hex?.trim()?.uppercase() ?: return true
    return normalized.isBlank() || normalized in DEFAULT_AND_LEGACY_ACCENT_HEXES
}

fun normalizeStylePresetId(raw: String?): String {
    return when (raw?.trim()?.lowercase()) {
        "editorial_paper", "clean_minimal", "deep_editorial" -> "editorial_paper"
        "compact_grid", "compact_productivity" -> "compact_grid"
        "nordic_slate", "nordic" -> "nordic_slate"
        "solaris_warmth", "solaris" -> "solaris_warmth"
        else -> "ink_ember_default"
    }
}

fun normalizeDensityId(raw: String?, presetId: String): String {
    return when (raw?.trim()?.lowercase()) {
        "spacious" -> "spacious"
        "compact" -> "compact"
        "comfortable" -> "comfortable"
        else -> if (presetId == "compact_grid") "compact" else "comfortable"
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

fun resolveTagChipColors(
    hex: String?,
    fallbackBg: Color,
    fallbackFg: Color
): Pair<Color, Color> {
    val bg = parseHexColorOrNull(hex) ?: return fallbackBg to fallbackFg
    val lum = bg.luminance()
    val fg = if (lum > 0.45f) InkEmberLightText else InkEmberLightOnPrimary
    return bg to fg
}

fun mapTier4FontPackToPresetId(fontPack: PluginFontPack?): String? {
    if (fontPack == null) return null
    val body = fontPack.bodyFont.trim().lowercase()
    val display = fontPack.displayFont.trim().lowercase()
    return when {
        body == "serif-editorial" -> "display_serif"
        display == "serif-editorial" -> "editorial_serif"
        body == "rounded-humanist" || display == "rounded-humanist" -> "clean_sans"
        body == "mono-tabular" || body == "system-mono" || display == "mono-tabular" -> "jetbrains_mono"
        else -> "inter"
    }
}

fun buildScreenStyleConfig(
    screenKey: String?,
    settings: ThemePersonalizationSettings?,
    presetOverride: String?,
    isDark: Boolean,
    tier4ThemePack: PluginThemePack? = null,
    tier4FontPack: PluginFontPack? = null,
    tier4FontScale: Float? = null,
    tier4ReducedMotion: Boolean = false
): SanctuaryStyleConfig {
    val screenOverride = screenKey?.let { settings?.screenOverrides?.get(it) }
    val rawPreset = screenOverride?.preset ?: settings?.activePreset ?: settings?.preset ?: presetOverride ?: "ink_ember_default"
    val preset = normalizeStylePresetId(rawPreset)
    val density = normalizeDensityId(screenOverride?.density ?: settings?.layoutDensity ?: settings?.density, preset)
    val radiusFactor = (settings?.borderRadiusFactor ?: when (preset) {
        "editorial_paper" -> 0.85
        "compact_grid" -> 0.72
        else -> 1.0
    }).toFloat().coerceIn(0.4f, 1.5f)

    // Only apply explicit custom accent overrides; Ink (#151515) & defaults preserve Light Ink / Dark Ivory primary
    val rawCustomHex = settings?.customAccentColor?.takeIf { !isDefaultOrLegacyAccentHex(it) }
        ?: settings?.accentColor?.takeIf { !isDefaultOrLegacyAccentHex(it) }
    val customAccent = parseHexColorOrNull(rawCustomHex)

    val padding = when (density) {
        "spacious" -> 20.dp
        "compact" -> 10.dp
        else -> 16.dp
    }
    val spacing = when (density) {
        "spacious" -> 14.dp
        "compact" -> 8.dp
        else -> 10.dp
    }
    val sectionGap = when (density) {
        "spacious" -> 26.dp
        "compact" -> 14.dp
        else -> 20.dp
    }
    val horizontalPad = when (density) {
        "spacious" -> 20.dp
        "compact" -> 12.dp
        else -> 16.dp
    }
    val defaultFontForPreset = when (preset) {
        "nordic_slate", "compact_grid" -> "inter"
        else -> "warm_editorial"
    }
    val resolvedFontPreset = normalizeFontPresetId(
        mapTier4FontPackToPresetId(tier4FontPack)
            ?: settings?.fontFamilyPreset?.takeIf { it.isNotBlank() }
            ?: defaultFontForPreset
    )
    val resolvedFontScale = (tier4FontScale ?: (settings?.fontScaleFactor ?: 1.0).toFloat()).coerceIn(0.85f, 2.0f)
    val effectiveReducedMotion = (settings?.reducedMotion == true) || tier4ReducedMotion

    val auditedTier4 = tier4ThemePack
        ?.takeIf { it.packId != "ink_ember_classic" }
        ?.let { PluginAppearanceAndMediaEngine.auditAndApplyThemePack(it) }
        ?.takeIf { it.effectivePack.packId != "ink_ember_classic" }
    val tier4Palette = auditedTier4?.let { if (isDark) it.effectivePack.dark else it.effectivePack.light }

    if (isDark) {
        val bg = when (preset) {
            "editorial_paper" -> EditorialDarkBg
            "compact_grid" -> CompactDarkBg
            "nordic_slate" -> NordicDarkBg
            "solaris_warmth" -> SolarisDarkBg
            else -> InkEmberDarkBg
        }
        val surface = when (preset) {
            "editorial_paper" -> EditorialDarkSurface
            "compact_grid" -> CompactDarkSurface
            "nordic_slate" -> NordicDarkSurface
            "solaris_warmth" -> SolarisDarkSurface
            else -> InkEmberDarkSurface
        }
        val surfaceRaised = when (preset) {
            "editorial_paper" -> EditorialDarkSurfaceRaised
            "compact_grid" -> CompactDarkSurfaceRaised
            "nordic_slate" -> NordicDarkSurfaceRaised
            "solaris_warmth" -> SolarisDarkSurfaceRaised
            else -> InkEmberDarkSurfaceRaised
        }
        val surfaceSunken = when (preset) {
            "editorial_paper" -> EditorialDarkSunken
            "compact_grid" -> CompactDarkSunken
            "nordic_slate" -> NordicDarkSunken
            "solaris_warmth" -> SolarisDarkSunken
            else -> InkEmberDarkSunken
        }
        val line = when (preset) {
            "editorial_paper" -> EditorialDarkLine
            "compact_grid" -> CompactDarkLine
            "nordic_slate" -> NordicDarkLine
            "solaris_warmth" -> SolarisDarkLine
            else -> InkEmberDarkLine
        }
        val lineStrong = when (preset) {
            "editorial_paper" -> EditorialDarkLineStrong
            "compact_grid" -> CompactDarkLineStrong
            "nordic_slate" -> NordicDarkLineStrong
            "solaris_warmth" -> SolarisDarkLineStrong
            else -> InkEmberDarkLineStrong
        }
        val outline = when (preset) {
            "editorial_paper" -> EditorialDarkOutline
            "compact_grid" -> CompactDarkOutline
            "nordic_slate" -> NordicDarkOutline
            "solaris_warmth" -> SolarisDarkOutline
            else -> InkEmberDarkOutline
        }
        val text = when (preset) {
            "editorial_paper" -> EditorialDarkText
            "compact_grid" -> CompactDarkText
            "nordic_slate" -> NordicDarkText
            "solaris_warmth" -> SolarisDarkText
            else -> InkEmberDarkText
        }
        val text2 = when (preset) {
            "editorial_paper" -> EditorialDarkText2
            "compact_grid" -> CompactDarkText2
            "nordic_slate" -> NordicDarkText2
            "solaris_warmth" -> SolarisDarkText2
            else -> InkEmberDarkText2
        }
        val text3 = when (preset) {
            "editorial_paper" -> EditorialDarkText3
            "compact_grid" -> CompactDarkText3
            "nordic_slate" -> NordicDarkText3
            "solaris_warmth" -> SolarisDarkText3
            else -> InkEmberDarkText3
        }
        val primary = when (preset) {
            "editorial_paper" -> EditorialDarkPrimary
            "nordic_slate" -> NordicDarkText
            "solaris_warmth" -> SolarisDarkText
            else -> InkEmberDarkPrimary
        }
        val defaultEmber = when (preset) {
            "nordic_slate" -> NordicDarkEmber
            "solaris_warmth" -> SolarisDarkEmber
            else -> InkEmberDarkEmber
        }
        val defaultEmberText = when (preset) {
            "nordic_slate" -> NordicDarkEmberText
            "solaris_warmth" -> SolarisDarkEmberText
            else -> InkEmberDarkEmberText
        }
        val ember = parseHexColorOrNull(tier4Palette?.ember) ?: customAccent ?: defaultEmber
        val onEmber = if (tier4Palette != null || customAccent != null) {
            if (ember.luminance() > 0.42f) InkEmberDarkOnPrimary else InkEmberLightOnPrimary
        } else {
            InkEmberDarkOnEmber
        }
        val emberText = parseHexColorOrNull(tier4Palette?.emberText) ?: if (customAccent != null) {
            if (customAccent.luminance() < 0.32f) lerp(customAccent, InkEmberDarkText, 0.55f) else customAccent
        } else {
            defaultEmberText
        }
        val resolvedBg = parseHexColorOrNull(tier4Palette?.bg) ?: bg
        val resolvedSurface = parseHexColorOrNull(tier4Palette?.surface) ?: surface
        val resolvedSurfaceRaised = parseHexColorOrNull(tier4Palette?.surface) ?: surfaceRaised
        val resolvedSurfaceSunken = parseHexColorOrNull(tier4Palette?.surfaceSunken) ?: surfaceSunken
        val resolvedLine = parseHexColorOrNull(tier4Palette?.line) ?: line
        val resolvedText = parseHexColorOrNull(tier4Palette?.text) ?: text
        val resolvedText2 = parseHexColorOrNull(tier4Palette?.text2) ?: text2
        val resolvedPrimary = parseHexColorOrNull(tier4Palette?.primary) ?: primary
        val resolvedOnPrimary = parseHexColorOrNull(tier4Palette?.onPrimary) ?: InkEmberDarkOnPrimary
        val emberSoft = if (tier4Palette != null) {
            lerp(resolvedSurface, ember, 0.16f)
        } else if (customAccent != null) {
            lerp(resolvedSurface, customAccent, 0.16f)
        } else when (preset) {
            "editorial_paper" -> EditorialDarkEmberSoft
            "nordic_slate" -> NordicDarkEmberSoft
            "solaris_warmth" -> SolarisDarkEmberSoft
            else -> InkEmberDarkEmberSoft
        }

        return SanctuaryStyleConfig(
            presetId = preset,
            density = density,
            borderRadiusFactor = radiusFactor,
            reducedMotion = effectiveReducedMotion,
            hapticsEnabled = settings?.enableHaptics ?: true,
            soundEnabled = settings?.soundTunePreference != "muted",
            fontFamilyPreset = resolvedFontPreset,
            fontScaleFactor = resolvedFontScale,
            isDark = true,
            accentColor = ember,
            warmSurface = resolvedSurface,
            amberAccent = emberText,
            cardPadding = padding,
            listSpacing = spacing,
            bg = resolvedBg,
            surface = resolvedSurface,
            surfaceRaised = resolvedSurfaceRaised,
            surfaceSunken = resolvedSurfaceSunken,
            line = resolvedLine,
            lineStrong = lineStrong,
            outline = outline,
            text = resolvedText,
            text2 = resolvedText2,
            text3 = text3,
            primary = resolvedPrimary,
            onPrimary = resolvedOnPrimary,
            ember = ember,
            onEmber = onEmber,
            emberText = emberText,
            emberSoft = emberSoft,
            ok = InkEmberDarkOk,
            okSoft = InkEmberDarkOkSoft,
            warn = InkEmberDarkWarn,
            warnSoft = InkEmberDarkWarnSoft,
            danger = InkEmberDarkDanger,
            dangerSoft = InkEmberDarkDangerSoft,
            catBody = CatBodyDark,
            catBodySoft = CatBodySoftDark,
            catBodyBorder = CatBodyBorderDark,
            catBodyInk = CatBodyInkDark,
            catMind = CatMindDark,
            catMindSoft = CatMindSoftDark,
            catMindBorder = CatMindBorderDark,
            catMindInk = CatMindInkDark,
            catWork = CatWorkDark,
            catWorkSoft = CatWorkSoftDark,
            catWorkBorder = CatWorkBorderDark,
            catWorkInk = CatWorkInkDark,
            catLearn = CatLearnDark,
            catLearnSoft = CatLearnSoftDark,
            catLearnBorder = CatLearnBorderDark,
            catLearnInk = CatLearnInkDark,
            catRest = CatRestDark,
            catRestSoft = CatRestSoftDark,
            catRestBorder = CatRestBorderDark,
            catRestInk = CatRestInkDark,
            catPeople = CatPeopleDark,
            catPeopleSoft = CatPeopleSoftDark,
            catPeopleBorder = CatPeopleBorderDark,
            catPeopleInk = CatPeopleInkDark,
            catJoy = CatJoyDark,
            catJoySoft = CatJoySoftDark,
            catJoyBorder = CatJoyBorderDark,
            catJoyInk = CatJoyInkDark,
            heat0 = HeatDark0,
            heat1 = HeatDark1,
            heat2 = HeatDark2,
            heat3 = HeatDark3,
            heat4 = HeatDark4,
            skyDawn = SkyHorizonDawnDark,
            skyPeak = SkyHorizonPeakDark,
            skyFlow = SkyHorizonFlowDark,
            skyDip = SkyHorizonDipDark,
            skyDusk = SkyHorizonDuskDark,
            skyNight = SkyHorizonNightDark,
            sage = CairnSageDark,
            softGreen = CairnSoftGreenDark,
            terracotta = CairnTerracottaDark,
            butter = CairnButterYellowDark,
            butterSoft = CatJoySoftDark,
            info = InkEmberDarkInfo,
            infoSoft = InkEmberDarkInfoSoft,
            focus = InkEmberDarkFocus,
            selection = emberText,
            selectionSoft = emberSoft,
            canopy = InkEmberDarkCanopy,
            canopySoft = InkEmberDarkCanopySoft,
            sectionGap = sectionGap,
            itemGap = spacing,
            screenHorizontalPadding = horizontalPad
        )
    } else {
        val bg = when (preset) {
            "editorial_paper" -> EditorialLightBg
            "compact_grid" -> CompactLightBg
            "nordic_slate" -> NordicLightBg
            "solaris_warmth" -> SolarisLightBg
            else -> InkEmberLightBg
        }
        val surface = when (preset) {
            "editorial_paper" -> EditorialLightSurface
            "compact_grid" -> CompactLightSurface
            "nordic_slate" -> NordicLightSurface
            "solaris_warmth" -> SolarisLightSurface
            else -> InkEmberLightSurface
        }
        val surfaceRaised = when (preset) {
            "editorial_paper" -> EditorialLightSurfaceRaised
            "compact_grid" -> CompactLightSurfaceRaised
            "nordic_slate" -> NordicLightSurfaceRaised
            "solaris_warmth" -> SolarisLightSurfaceRaised
            else -> InkEmberLightSurfaceRaised
        }
        val surfaceSunken = when (preset) {
            "editorial_paper" -> EditorialLightSunken
            "compact_grid" -> CompactLightSunken
            "nordic_slate" -> NordicLightSunken
            "solaris_warmth" -> SolarisLightSunken
            else -> InkEmberLightSunken
        }
        val line = when (preset) {
            "editorial_paper" -> EditorialLightLine
            "compact_grid" -> CompactLightLine
            "nordic_slate" -> NordicLightLine
            "solaris_warmth" -> SolarisLightLine
            else -> InkEmberLightLine
        }
        val lineStrong = when (preset) {
            "editorial_paper" -> EditorialLightLineStrong
            "compact_grid" -> CompactLightLineStrong
            "nordic_slate" -> NordicLightLineStrong
            "solaris_warmth" -> SolarisLightLineStrong
            else -> InkEmberLightLineStrong
        }
        val outline = when (preset) {
            "editorial_paper" -> EditorialLightOutline
            "compact_grid" -> CompactLightOutline
            "nordic_slate" -> NordicLightOutline
            "solaris_warmth" -> SolarisLightOutline
            else -> InkEmberLightOutline
        }
        val text = when (preset) {
            "editorial_paper" -> EditorialLightText
            "compact_grid" -> CompactLightText
            "nordic_slate" -> NordicLightText
            "solaris_warmth" -> SolarisLightText
            else -> InkEmberLightText
        }
        val text2 = when (preset) {
            "editorial_paper" -> EditorialLightText2
            "compact_grid" -> CompactLightText2
            "nordic_slate" -> NordicLightText2
            "solaris_warmth" -> SolarisLightText2
            else -> InkEmberLightText2
        }
        val text3 = when (preset) {
            "editorial_paper" -> EditorialLightText3
            "compact_grid" -> CompactLightText3
            "nordic_slate" -> NordicLightText3
            "solaris_warmth" -> SolarisLightText3
            else -> InkEmberLightText3
        }
        val defaultEmber = when (preset) {
            "nordic_slate" -> NordicLightEmber
            "solaris_warmth" -> SolarisLightEmber
            else -> InkEmberLightEmber
        }
        val defaultEmberText = when (preset) {
            "nordic_slate" -> NordicLightEmberText
            "solaris_warmth" -> SolarisLightEmberText
            else -> InkEmberLightEmberText
        }
        val ember = parseHexColorOrNull(tier4Palette?.ember) ?: customAccent ?: defaultEmber
        val onEmber = if (tier4Palette != null || customAccent != null) {
            if (ember.luminance() > 0.42f) InkEmberDarkOnPrimary else InkEmberLightOnPrimary
        } else {
            InkEmberLightOnEmber
        }
        val emberText = parseHexColorOrNull(tier4Palette?.emberText) ?: if (customAccent != null) {
            if (customAccent.luminance() > 0.45f) lerp(customAccent, InkEmberLightText, 0.28f) else customAccent
        } else {
            defaultEmberText
        }
        val resolvedBg = parseHexColorOrNull(tier4Palette?.bg) ?: bg
        val resolvedSurface = parseHexColorOrNull(tier4Palette?.surface) ?: surface
        val resolvedSurfaceRaised = parseHexColorOrNull(tier4Palette?.surface) ?: surfaceRaised
        val resolvedSurfaceSunken = parseHexColorOrNull(tier4Palette?.surfaceSunken) ?: surfaceSunken
        val resolvedLine = parseHexColorOrNull(tier4Palette?.line) ?: line
        val resolvedText = parseHexColorOrNull(tier4Palette?.text) ?: text
        val resolvedText2 = parseHexColorOrNull(tier4Palette?.text2) ?: text2
        val resolvedPrimary = parseHexColorOrNull(tier4Palette?.primary) ?: when (preset) {
            "nordic_slate" -> NordicLightText
            "solaris_warmth" -> SolarisLightText
            else -> InkEmberLightPrimary
        }
        val resolvedOnPrimary = parseHexColorOrNull(tier4Palette?.onPrimary) ?: InkEmberLightOnPrimary
        val emberSoft = if (tier4Palette != null) {
            lerp(resolvedSurface, ember, 0.12f)
        } else if (customAccent != null) {
            lerp(resolvedSurface, customAccent, 0.12f)
        } else when (preset) {
            "nordic_slate" -> NordicLightEmberSoft
            "solaris_warmth" -> SolarisLightEmberSoft
            else -> InkEmberLightEmberSoft
        }

        return SanctuaryStyleConfig(
            presetId = preset,
            density = density,
            borderRadiusFactor = radiusFactor,
            reducedMotion = effectiveReducedMotion,
            hapticsEnabled = settings?.enableHaptics ?: true,
            soundEnabled = settings?.soundTunePreference != "muted",
            fontFamilyPreset = resolvedFontPreset,
            fontScaleFactor = resolvedFontScale,
            isDark = false,
            accentColor = ember,
            warmSurface = resolvedSurface,
            amberAccent = emberText,
            cardPadding = padding,
            listSpacing = spacing,
            bg = resolvedBg,
            surface = resolvedSurface,
            surfaceRaised = resolvedSurfaceRaised,
            surfaceSunken = resolvedSurfaceSunken,
            line = resolvedLine,
            lineStrong = lineStrong,
            outline = outline,
            text = resolvedText,
            text2 = resolvedText2,
            text3 = text3,
            primary = resolvedPrimary,
            onPrimary = resolvedOnPrimary,
            ember = ember,
            onEmber = onEmber,
            emberText = emberText,
            emberSoft = emberSoft,
            ok = InkEmberLightOk,
            okSoft = InkEmberLightOkSoft,
            warn = InkEmberLightWarn,
            warnSoft = InkEmberLightWarnSoft,
            danger = InkEmberLightDanger,
            dangerSoft = InkEmberLightDangerSoft,
            catBody = CatBodyLight,
            catBodySoft = CatBodySoftLight,
            catBodyBorder = CatBodyBorderLight,
            catBodyInk = CatBodyInkLight,
            catMind = CatMindLight,
            catMindSoft = CatMindSoftLight,
            catMindBorder = CatMindBorderLight,
            catMindInk = CatMindInkLight,
            catWork = CatWorkLight,
            catWorkSoft = CatWorkSoftLight,
            catWorkBorder = CatWorkBorderLight,
            catWorkInk = CatWorkInkLight,
            catLearn = CatLearnLight,
            catLearnSoft = CatLearnSoftLight,
            catLearnBorder = CatLearnBorderLight,
            catLearnInk = CatLearnInkLight,
            catRest = CatRestLight,
            catRestSoft = CatRestSoftLight,
            catRestBorder = CatRestBorderLight,
            catRestInk = CatRestInkLight,
            catPeople = CatPeopleLight,
            catPeopleSoft = CatPeopleSoftLight,
            catPeopleBorder = CatPeopleBorderLight,
            catPeopleInk = CatPeopleInkLight,
            catJoy = CatJoyLight,
            catJoySoft = CatJoySoftLight,
            catJoyBorder = CatJoyBorderLight,
            catJoyInk = CatJoyInkLight,
            heat0 = HeatLight0,
            heat1 = HeatLight1,
            heat2 = HeatLight2,
            heat3 = HeatLight3,
            heat4 = HeatLight4,
            skyDawn = SkyHorizonDawnLight,
            skyPeak = SkyHorizonPeakLight,
            skyFlow = SkyHorizonFlowLight,
            skyDip = SkyHorizonDipLight,
            skyDusk = SkyHorizonDuskLight,
            skyNight = SkyHorizonNightLight,
            sage = CairnSageLight,
            softGreen = CairnSoftGreenLight,
            terracotta = CairnTerracottaLight,
            butter = CairnButterYellowLight,
            butterSoft = CairnButterSoftLight,
            info = InkEmberLightInfo,
            infoSoft = InkEmberLightInfoSoft,
            focus = InkEmberLightFocus,
            selection = emberText,
            selectionSoft = emberSoft,
            canopy = InkEmberLightCanopy,
            canopySoft = InkEmberLightCanopySoft,
            sectionGap = sectionGap,
            itemGap = spacing,
            screenHorizontalPadding = horizontalPad
        )
    }
}

fun buildStyleConfig(
    settings: ThemePersonalizationSettings?,
    presetOverride: String?,
    isDark: Boolean,
    tier4ThemePack: PluginThemePack? = null,
    tier4FontPack: PluginFontPack? = null,
    tier4FontScale: Float? = null,
    tier4ReducedMotion: Boolean = false
): SanctuaryStyleConfig = buildScreenStyleConfig(
    screenKey = null,
    settings = settings,
    presetOverride = presetOverride,
    isDark = isDark,
    tier4ThemePack = tier4ThemePack,
    tier4FontPack = tier4FontPack,
    tier4FontScale = tier4FontScale,
    tier4ReducedMotion = tier4ReducedMotion
)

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
            outline = style.lineStrong,
            outlineVariant = style.line,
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
            outline = style.lineStrong,
            outlineVariant = style.line,
            error = style.danger,
            onError = InkEmberLightOnPrimary,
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

@Composable
fun ResolveScreenSanctuaryStyle(
    screenKey: String?,
    themeSettings: ThemePersonalizationSettings?,
    presetOverride: String?,
    isDarkMode: Boolean,
    tier4ThemePack: PluginThemePack? = null,
    tier4FontPack: PluginFontPack? = null,
    tier4FontScale: Float? = null,
    tier4ReducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val hasOverride = screenKey != null && themeSettings?.screenOverrides?.containsKey(screenKey) == true
    if (!hasOverride) {
        content()
        return
    }
    val resolvedStyle = buildScreenStyleConfig(
        screenKey = screenKey,
        settings = themeSettings,
        presetOverride = presetOverride,
        isDark = isDarkMode,
        tier4ThemePack = tier4ThemePack,
        tier4FontPack = tier4FontPack,
        tier4FontScale = tier4FontScale,
        tier4ReducedMotion = tier4ReducedMotion
    )
    CompositionLocalProvider(LocalSanctuaryStyle provides resolvedStyle) {
        androidx.compose.material3.MaterialTheme(
            colorScheme = buildColorSchemeForPreset(resolvedStyle, isDarkMode),
            typography = buildTypographyForPreset(resolvedStyle.fontFamilyPreset, resolvedStyle.fontScaleFactor),
            shapes = buildShapesForPreset(resolvedStyle.borderRadiusFactor),
            content = content
        )
    }
}
