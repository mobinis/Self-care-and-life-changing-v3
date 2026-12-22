package com.selfcarehero.nativeapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.selfcarehero.nativeapp.R

val CairnSansFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

val CairnMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold)
)

val CairnSerifFamily = FontFamily(
    Font(R.font.noto_serif_regular, FontWeight.Normal),
    Font(R.font.noto_serif_bold, FontWeight.Medium),
    Font(R.font.noto_serif_bold, FontWeight.SemiBold),
    Font(R.font.noto_serif_bold, FontWeight.Bold)
)

val CairnDisplaySerifFamily = FontFamily(
    Font(R.font.noto_serif_display_regular, FontWeight.Normal),
    Font(R.font.noto_serif_display_bold, FontWeight.Medium),
    Font(R.font.noto_serif_display_bold, FontWeight.SemiBold),
    Font(R.font.noto_serif_display_bold, FontWeight.Bold)
)

val CairnHumanistSansFamily = FontFamily(
    Font(R.font.noto_sans_regular, FontWeight.Normal),
    Font(R.font.noto_sans_bold, FontWeight.Medium),
    Font(R.font.noto_sans_bold, FontWeight.SemiBold),
    Font(R.font.noto_sans_bold, FontWeight.Bold)
)

data class FontPresetMeta(
    val id: String,
    val title: String,
    val subtitle: String,
    val specimen: String,
    val bodyFamily: FontFamily,
    val displayFamily: FontFamily
)

val CairnFontPresets: List<FontPresetMeta> = listOf(
    FontPresetMeta(
        id = "warm_editorial",
        title = "Warm Editorial (Default)",
        subtitle = "Expressive Noto Serif Display headings paired with crisp Inter body (offline Fraunces pairing).",
        specimen = "Quiet clarity · 08:30",
        bodyFamily = CairnSansFamily,
        displayFamily = CairnDisplaySerifFamily
    ),
    FontPresetMeta(
        id = "inter",
        title = "Inter Crisp",
        subtitle = "Modern neo-grotesque for high legibility across dense lists.",
        specimen = "Quiet clarity · 08:30",
        bodyFamily = CairnSansFamily,
        displayFamily = CairnSansFamily
    ),
    FontPresetMeta(
        id = "editorial_serif",
        title = "Editorial Serif",
        subtitle = "Warm literary Noto Serif headings paired with clean Inter body.",
        specimen = "Reflective journal · 08:30",
        bodyFamily = CairnSansFamily,
        displayFamily = CairnSerifFamily
    ),
    FontPresetMeta(
        id = "display_serif",
        title = "High-Contrast Serif",
        subtitle = "Full Noto Serif body and expressive display headings.",
        specimen = "Stoic evening review · 08:30",
        bodyFamily = CairnSerifFamily,
        displayFamily = CairnDisplaySerifFamily
    ),
    FontPresetMeta(
        id = "clean_sans",
        title = "Noto Humanist",
        subtitle = "Open, calm humanist sans-serif for extended reading sessions.",
        specimen = "Calm practice · 08:30",
        bodyFamily = CairnHumanistSansFamily,
        displayFamily = CairnHumanistSansFamily
    ),
    FontPresetMeta(
        id = "jetbrains_mono",
        title = "JetBrains Precision",
        subtitle = "Technical monospace clarity for schedules, telemetry & notes.",
        specimen = "BLOCK_08:30 // +25M",
        bodyFamily = CairnMonoFamily,
        displayFamily = CairnMonoFamily
    )
)

fun normalizeFontPresetId(raw: String?): String {
    val clean = raw?.trim()?.lowercase()
    return CairnFontPresets.firstOrNull { it.id == clean }?.id ?: "warm_editorial"
}

fun resolveFontPresetMeta(raw: String?): FontPresetMeta {
    val id = normalizeFontPresetId(raw)
    return CairnFontPresets.firstOrNull { it.id == id } ?: CairnFontPresets.first()
}

fun buildTypographyForPreset(fontPresetId: String?, fontScaleFactor: Float = 1.0f): Typography {
    val meta = resolveFontPresetMeta(fontPresetId)
    val s = fontScaleFactor.coerceIn(0.85f, 2.0f)
    val body = meta.bodyFamily
    val display = meta.displayFamily

    return Typography(
        displaySmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (32f * s).sp,
            lineHeight = (38f * s).sp,
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (26f * s).sp,
            lineHeight = (32f * s).sp,
            letterSpacing = (-0.4).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (22f * s).sp,
            lineHeight = (28f * s).sp,
            letterSpacing = (-0.3).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (19f * s).sp,
            lineHeight = (25f * s).sp,
            letterSpacing = (-0.25).sp
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Medium,
            fontSize = (17f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = (-0.2).sp
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15f * s).sp,
            lineHeight = (21f * s).sp,
            letterSpacing = (-0.15).sp
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13.5f * s).sp,
            lineHeight = (18f * s).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = (15f * s).sp,
            lineHeight = (23f * s).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = (13.5f * s).sp,
            lineHeight = (20f * s).sp
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = (11.5f * s).sp,
            lineHeight = (15f * s).sp
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = (10.5f * s).sp,
            lineHeight = (14f * s).sp
        )
    )
}

val SageTypography = buildTypographyForPreset("warm_editorial", 1.0f)

val CairnMonospaceNumber = TextStyle(
    fontFamily = CairnMonoFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 18.sp,
    fontFeatureSettings = "tnum"
)

val CairnTabularBody = TextStyle(
    fontFamily = CairnSansFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    fontFeatureSettings = "tnum"
)

val CairnSectionKicker = TextStyle(
    fontFamily = CairnSansFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.7.sp
)
