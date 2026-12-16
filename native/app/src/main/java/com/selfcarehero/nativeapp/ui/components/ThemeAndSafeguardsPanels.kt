package com.selfcarehero.nativeapp.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.theme.CairnFontPresets
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.CompactDarkBg
import com.selfcarehero.nativeapp.ui.theme.CompactDarkSurface
import com.selfcarehero.nativeapp.ui.theme.CompactLightBg
import com.selfcarehero.nativeapp.ui.theme.CompactLightSurface
import com.selfcarehero.nativeapp.ui.theme.EditorialDarkBg
import com.selfcarehero.nativeapp.ui.theme.EditorialDarkPrimary
import com.selfcarehero.nativeapp.ui.theme.EditorialDarkSurface
import com.selfcarehero.nativeapp.ui.theme.EditorialLightBg
import com.selfcarehero.nativeapp.ui.theme.EditorialLightSurface
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkBg
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkPrimary
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkSurface
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightBg
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightEmberText
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightPrimary
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightSurface
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.NordicDarkBg
import com.selfcarehero.nativeapp.ui.theme.NordicDarkEmber
import com.selfcarehero.nativeapp.ui.theme.NordicDarkSurface
import com.selfcarehero.nativeapp.ui.theme.NordicLightBg
import com.selfcarehero.nativeapp.ui.theme.NordicLightEmber
import com.selfcarehero.nativeapp.ui.theme.NordicLightSurface
import com.selfcarehero.nativeapp.ui.theme.SolarisDarkBg
import com.selfcarehero.nativeapp.ui.theme.SolarisDarkEmber
import com.selfcarehero.nativeapp.ui.theme.SolarisDarkSurface
import com.selfcarehero.nativeapp.ui.theme.SolarisLightBg
import com.selfcarehero.nativeapp.ui.theme.SolarisLightEmber
import com.selfcarehero.nativeapp.ui.theme.SolarisLightSurface
import com.selfcarehero.nativeapp.ui.theme.ThemeSwatchAmber
import com.selfcarehero.nativeapp.ui.theme.ThemeSwatchCobalt
import com.selfcarehero.nativeapp.ui.theme.ThemeSwatchForest
import com.selfcarehero.nativeapp.ui.theme.isDefaultOrLegacyAccentHex
import com.selfcarehero.nativeapp.ui.theme.normalizeDensityId
import com.selfcarehero.nativeapp.ui.theme.normalizeFontPresetId
import com.selfcarehero.nativeapp.ui.theme.normalizeStylePresetId
import com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

private data class PresetCardMeta(
    val id: String,
    val title: String,
    val subtitle: String,
    val markerHex: String,
    val previewBg: Color,
    val previewSurface: Color,
    val previewMarker: Color
)

private data class AccentOptionMeta(
    val label: String,
    val hex: String?,
    val swatchColor: Color
)

private val THEME_OVERRIDE_SCREENS = listOf(
    "today" to "Today",
    "body" to "Practices & Pillars",
    "growth" to "Life Systems",
    "workout" to "Workout Training",
    "studio" to "Transformation Studio",
    "reflect" to "Reviews & Reflection"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemePersonalizationPanel(
    viewModel: SanctuaryViewModel,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    showUniversalTagsManager: Boolean = true
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val theme = appState.themePersonalization ?: ThemePersonalizationSettings()

    val currentPreset = remember(theme, prefs.stylePreset) {
        normalizeStylePresetId(theme.activePreset ?: theme.preset ?: prefs.stylePreset)
    }
    val currentDensity = remember(theme, currentPreset) {
        normalizeDensityId(theme.layoutDensity ?: theme.density, currentPreset)
    }
    val radiusFactor = remember(theme.borderRadiusFactor) {
        (theme.borderRadiusFactor ?: 1.0).toFloat().coerceIn(0.4f, 1.4f)
    }
    val currentCustomHex = remember(theme) {
        theme.customAccentColor?.takeIf { !isDefaultOrLegacyAccentHex(it) }
            ?: theme.accentColor?.takeIf { !isDefaultOrLegacyAccentHex(it) }
    }

    var hexDraft by remember(currentCustomHex) { mutableStateOf(currentCustomHex ?: "") }
    var radiusDraft by remember(radiusFactor) { mutableFloatStateOf(radiusFactor) }
    var expandedOverrideScreen by rememberSaveable { mutableStateOf<String?>(null) }
    var newTagName by rememberSaveable { mutableStateOf("") }
    var newTagColorHex by rememberSaveable { mutableStateOf("#10B981") }

    val currentFontPreset = remember(theme.fontFamilyPreset) {
        normalizeFontPresetId(theme.fontFamilyPreset)
    }
    val currentFontScale = remember(theme.fontScaleFactor) {
        (theme.fontScaleFactor ?: 1.0).toFloat().coerceIn(0.85f, 1.3f)
    }

    val presets = listOf(
        PresetCardMeta(
            id = "ink_ember_default",
            title = "Ink & Ember Default",
            subtitle = "Warm stone paper in light mode, true charcoal ink in dark mode, single Ember marker.",
            markerHex = if (isDarkMode) "#FF7A45" else "#E4572E",
            previewBg = if (isDarkMode) InkEmberDarkBg else InkEmberLightBg,
            previewSurface = if (isDarkMode) InkEmberDarkSurface else InkEmberLightSurface,
            previewMarker = if (isDarkMode) InkEmberDarkEmber else InkEmberLightEmber
        ),
        PresetCardMeta(
            id = "editorial_paper",
            title = "Editorial Paper",
            subtitle = "Quieter hairline surfaces, relaxed reading spacing, and restrained Ember emphasis.",
            markerHex = if (isDarkMode) "#F2F1ED" else "#151515",
            previewBg = if (isDarkMode) EditorialDarkBg else EditorialLightBg,
            previewSurface = if (isDarkMode) EditorialDarkSurface else EditorialLightSurface,
            previewMarker = if (isDarkMode) EditorialDarkPrimary else InkEmberLightPrimary
        ),
        PresetCardMeta(
            id = "compact_grid",
            title = "Compact Grid",
            subtitle = "Tighter vertical rhythm and crisp 8–10dp corners for structured planning.",
            markerHex = if (isDarkMode) "#FF7A45" else "#B33F1C",
            previewBg = if (isDarkMode) CompactDarkBg else CompactLightBg,
            previewSurface = if (isDarkMode) CompactDarkSurface else CompactLightSurface,
            previewMarker = if (isDarkMode) InkEmberDarkEmber else InkEmberLightEmberText
        ),
        PresetCardMeta(
            id = "nordic_slate",
            title = "Nordic Slate",
            subtitle = "Cool mineral slate canvas with focused cobalt signal contrast.",
            markerHex = if (isDarkMode) "#60A5FA" else "#2563EB",
            previewBg = if (isDarkMode) NordicDarkBg else NordicLightBg,
            previewSurface = if (isDarkMode) NordicDarkSurface else NordicLightSurface,
            previewMarker = if (isDarkMode) NordicDarkEmber else NordicLightEmber
        ),
        PresetCardMeta(
            id = "solaris_warmth",
            title = "Solaris Warmth",
            subtitle = "Sunlit parchment paper with warm terracotta glow for reflective sessions.",
            markerHex = if (isDarkMode) "#F59E0B" else "#D97706",
            previewBg = if (isDarkMode) SolarisDarkBg else SolarisLightBg,
            previewSurface = if (isDarkMode) SolarisDarkSurface else SolarisLightSurface,
            previewMarker = if (isDarkMode) SolarisDarkEmber else SolarisLightEmber
        )
    )

    val accentOptions = listOf(
        AccentOptionMeta("Default Ember", null, if (isDarkMode) InkEmberDarkEmber else InkEmberLightEmber),
        AccentOptionMeta("Ink / Ivory", null, if (isDarkMode) InkEmberDarkPrimary else InkEmberLightPrimary),
        AccentOptionMeta("Forest", "#2F7A4D", ThemeSwatchForest),
        AccentOptionMeta("Cobalt", "#3B82F6", ThemeSwatchCobalt),
        AccentOptionMeta("Amber", "#D97706", ThemeSwatchAmber)
    )

    fun commitTheme(transform: (ThemePersonalizationSettings) -> ThemePersonalizationSettings) {
        viewModel.updateThemePersonalization(transform(theme))
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.surfaceSunken,
                        border = BorderStroke(1.dp, style.line),
                        tonalElevation = 0.dp
                    ) {
                        Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                            Icon(CairnIcons.Palette, contentDescription = null, tint = style.text, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Theme & Interface Styling",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            "Presets, layered charcoal dark mode, density, accent markers & per-screen overrides.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }
                IconButton(
                    onClick = {
                        viewModel.updateThemePersonalization(
                            ThemePersonalizationSettings(
                                activePreset = "ink_ember_default",
                                preset = "ink_ember_default",
                                layoutDensity = "comfortable",
                                density = "comfortable",
                                desktopLayoutMode = "wide",
                                accentColor = "#E4572E",
                                customAccentColor = null,
                                borderRadiusFactor = 1.0,
                                reducedMotion = false,
                                soundTunePreference = "calm_bell",
                                enableHaptics = true,
                                enablePersistentAlarmOverlay = true,
                                screenOverrides = emptyMap(),
                                fontFamilyPreset = "inter",
                                fontScaleFactor = 1.0
                            )
                        )
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(CairnIcons.RefreshCw, contentDescription = "Reset theme to defaults", tint = style.text2, modifier = Modifier.size(18.dp))
                }
            }

            HorizontalDivider(color = style.line)

            // Dark Mode toggle (layered charcoal Ink & Ember dark mode, never flat black)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        "Dark Mode",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        if (isDarkMode) "Layered charcoal surfaces active with calibrated Ink & Ember contrast." else "Warm stone paper surface with crisp Ink typography.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                CairnSwitch(
                    checked = isDarkMode,
                    onCheckedChange = { viewModel.toggleDarkMode() },
                    contentDescriptionLabel = "Dark Mode"
                )
            }

            HorizontalDivider(color = style.line)

            // 1. Visual Style Presets
            Text("VISUAL STYLE PRESETS", style = CairnSectionKicker, color = style.text2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { presetMeta ->
                    val selected = currentPreset == presetMeta.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(style.cardCorner))
                            .clickable(role = Role.Button) {
                                commitTheme {
                                    it.copy(
                                        activePreset = presetMeta.id,
                                        preset = presetMeta.id
                                    )
                                }
                            },
                        shape = RoundedCornerShape(style.cardCorner),
                        color = if (selected) style.emberSoft else style.surfaceSunken,
                        border = BorderStroke(1.dp, if (selected) style.ember else style.line),
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    presetMeta.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                if (selected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = style.primary,
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(CairnIcons.Check, contentDescription = "Selected", tint = style.onPrimary, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                            Text(presetMeta.subtitle, style = MaterialTheme.typography.bodySmall, color = style.text2)
                            HorizontalDivider(color = style.line)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(presetMeta.previewBg)
                                        .border(1.dp, style.lineStrong, CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(presetMeta.previewSurface)
                                        .border(1.dp, style.lineStrong, CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(presetMeta.previewMarker)
                                        .border(1.dp, style.lineStrong, CircleShape)
                                )
                                Text(
                                    "Marker ${presetMeta.markerHex}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = style.line)

            // 2. Layout Density (Spacious | Comfortable | Compact)
            Text("LAYOUT DENSITY", style = CairnSectionKicker, color = style.text2)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "spacious" to "Spacious",
                    "comfortable" to "Balanced",
                    "compact" to "Compact"
                ).forEach { (id, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = currentDensity == id,
                        onClick = {
                            commitTheme { it.copy(layoutDensity = id, density = id) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = style.line)

            // 2b. Typography & Bundled Fonts
            Text("FONT FAMILY & TEXT SCALE", style = CairnSectionKicker, color = style.text2)
            Text(
                "Bundled offline typefaces and global text scaling across every native tab.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnFontPresets.forEach { fontMeta ->
                    val selected = currentFontPreset == fontMeta.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.cardCorner))
                            .clickable(role = Role.RadioButton) {
                                commitTheme { it.copy(fontFamilyPreset = fontMeta.id) }
                            },
                        shape = RoundedCornerShape(style.cardCorner),
                        color = if (selected) style.emberSoft else style.surfaceSunken,
                        border = BorderStroke(1.dp, if (selected) style.ember else style.line),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    fontMeta.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = fontMeta.displayFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    fontMeta.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                            Text(
                                fontMeta.specimen,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = fontMeta.bodyFamily,
                                color = if (selected) style.emberText else style.text2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    0.9f to "90%",
                    1.0f to "100%",
                    1.1f to "110%",
                    1.2f to "120%"
                ).forEach { (scaleVal, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = kotlin.math.abs(currentFontScale - scaleVal) < 0.04f,
                        onClick = {
                            commitTheme { it.copy(fontScaleFactor = scaleVal.toDouble()) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = style.line)

            // 3. Accent Marker Override (Ember marker only — preserves Primary Ink / Ivory contrast!)
            Text("EMBER ACCENT MARKER", style = CairnSectionKicker, color = style.text2)
            Text(
                "Customizes your focus marker tint while keeping Dark Mode surfaces and Primary Ink buttons high-contrast.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                accentOptions.forEachIndexed { idx, opt ->
                    val isDefaultSelection = currentCustomHex == null && idx == 0
                    val isSelected = isDefaultSelection ||
                        (opt.hex != null && opt.hex.equals(currentCustomHex, ignoreCase = true))
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable {
                                hexDraft = opt.hex ?: ""
                                commitTheme {
                                    it.copy(
                                        accentColor = opt.hex ?: "#E4572E",
                                        customAccentColor = opt.hex
                                    )
                                }
                            },
                        shape = RoundedCornerShape(style.smallCorner),
                        color = if (isSelected) style.emberSoft else style.surfaceSunken,
                        border = BorderStroke(1.dp, if (isSelected) style.ember else style.lineStrong),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(opt.swatchColor)
                                    .border(1.dp, style.lineStrong, CircleShape)
                            )
                            Text(
                                opt.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) style.emberText else style.text
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = hexDraft,
                    onValueChange = { hexDraft = it },
                    label = { Text("Custom Hex (optional, e.g. #2F7A4D)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                CairnSecondaryButton(
                    onClick = {
                        val trimmed = hexDraft.trim()
                        if (isDefaultOrLegacyAccentHex(trimmed)) {
                            hexDraft = ""
                            commitTheme { it.copy(accentColor = "#E4572E", customAccentColor = null) }
                        } else if (parseHexColorOrNull(trimmed) != null) {
                            val normalized = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
                            commitTheme { it.copy(accentColor = normalized, customAccentColor = normalized) }
                        } else {
                            viewModel.showToast("Enter valid 6-digit hex like #2F7A4D")
                        }
                    }
                ) { Text("Apply") }
            }

            Text(
                "Corner Radius Scale: ${(radiusDraft * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = CairnMonoFamily,
                color = style.text2
            )
            CairnSlider(
                value = radiusDraft,
                onValueChange = { radiusDraft = it },
                valueRange = 0.5f..1.4f,
                onValueChangeFinished = {
                    commitTheme { it.copy(borderRadiusFactor = radiusDraft.toDouble()) }
                }
            )

            HorizontalDivider(color = style.line)

            // 4. Tactile Feel & Audio Feedback
            Text("FEEDBACK & MOTION", style = CairnSectionKicker, color = style.text2)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Haptic Vibration", style = MaterialTheme.typography.bodySmall, color = style.text)
                CairnSwitch(
                    checked = theme.enableHaptics ?: true,
                    onCheckedChange = { checked -> commitTheme { it.copy(enableHaptics = checked) } },
                    contentDescriptionLabel = "Haptic Vibration"
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Reduced Motion", style = MaterialTheme.typography.bodySmall, color = style.text)
                CairnSwitch(
                    checked = theme.reducedMotion == true,
                    onCheckedChange = { checked -> commitTheme { it.copy(reducedMotion = checked) } },
                    contentDescriptionLabel = "Reduced Motion"
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Chime & Sound Cues", style = MaterialTheme.typography.bodySmall, color = style.text)
                CairnSwitch(
                    checked = theme.soundTunePreference != "muted",
                    onCheckedChange = { enabled ->
                        commitTheme { it.copy(soundTunePreference = if (enabled) "calm_bell" else "muted") }
                    },
                    contentDescriptionLabel = "Chime and Sound Cues"
                )
            }
        }

        // 5. Per-Screen Layout Overrides (matching Web ThemePersonalizationManager)
        CairnCard {
            Text("PER-SCREEN LAYOUT OVERRIDES (OPTIONAL)", style = CairnSectionKicker, color = style.text2)
            Text(
                "Set a specific preset for an individual view while keeping your global default elsewhere.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                THEME_OVERRIDE_SCREENS.forEach { (screenId, screenTitle) ->
                    val override = theme.screenOverrides?.get(screenId)
                    val activeLabel = override?.preset?.let {
                        when (normalizeStylePresetId(it)) {
                            "editorial_paper" -> "Editorial Paper"
                            "compact_grid" -> "Compact Grid"
                            "nordic_slate" -> "Nordic Slate"
                            "solaris_warmth" -> "Solaris Warmth"
                            else -> "Ink & Ember"
                        }
                    } ?: "Global Default"
                    val isExpanded = expandedOverrideScreen == screenId
                    CairnSunkenBox {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    expandedOverrideScreen = if (isExpanded) null else screenId
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                screenTitle,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = style.text,
                                modifier = Modifier.weight(1f)
                            )
                            CairnTagBadge(
                                text = activeLabel,
                                isEmber = override != null
                            )
                        }
                        if (isExpanded) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CairnSelectChip(
                                    label = "Global Default",
                                    selected = override == null,
                                    onClick = { viewModel.clearScreenLayoutOverride(screenId) }
                                )
                                presets.forEach { p ->
                                    CairnSelectChip(
                                        label = p.title,
                                        selected = override?.preset == p.id,
                                        onClick = { viewModel.setScreenLayoutOverride(screenId, p.id, override?.density) },
                                        isEmberHighlight = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Universal Custom Tags Library
        if (showUniversalTagsManager) {
            CairnCard {
                Text("UNIVERSAL TAGS LIBRARY (${appState.sharedTags.size})", style = CairnSectionKicker, color = style.text2)
                Text(
                    "Manage tags used across practices, goals, milestones, reflections & time blocks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it },
                        label = { Text("New Tag Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    CairnPrimaryButton(
                        onClick = {
                            if (newTagName.isNotBlank()) {
                                viewModel.upsertSharedTag(newTagName, newTagColorHex)
                                newTagName = ""
                            }
                        },
                        enabled = newTagName.isNotBlank()
                    ) { Text("Add") }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("#10B981", "#E4572E", "#3B82F6", "#D97706", "#8B5CF6").forEach { hex ->
                        val active = newTagColorHex.equals(hex, true)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { newTagColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColorOrNull(hex) ?: style.ember)
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) style.text else style.lineStrong,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
                if (appState.sharedTags.isEmpty()) {
                    CairnSunkenBox {
                        Text("No universal tags created yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        appState.sharedTags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(style.smallCorner),
                                color = style.surfaceSunken,
                                border = BorderStroke(1.dp, style.line),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColorOrNull(tag.color) ?: style.ok)
                                    )
                                    Text(tag.name, style = MaterialTheme.typography.labelMedium, color = style.text)
                                    IconButton(
                                        onClick = { viewModel.deleteSharedTag(tag.id) },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(CairnIcons.X, contentDescription = "Delete ${tag.name}", tint = style.text2, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DataSafeguardsPanel(
    viewModel: SanctuaryViewModel,
    modifier: Modifier = Modifier,
    onOpenPlugins: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val appState by viewModel.appState.collectAsState()
    val preview by viewModel.pendingImportPreview.collectAsState()
    val preImportRestorePointMs by viewModel.preImportRestorePointMs.collectAsState()
    val syncToken by viewModel.encryptedSyncToken.collectAsState()

    var subTab by rememberSaveable { mutableStateOf("backup") } // backup | restore | archive | pin | reset
    var snapshotLabel by rememberSaveable { mutableStateOf("") }
    var pastedJson by remember { mutableStateOf("") }
    var restoreConfirmInput by remember { mutableStateOf("") }
    var archivePassphrase by remember { mutableStateOf("") }
    var showArchiveChars by remember { mutableStateOf(false) }
    var pasteToken by remember { mutableStateOf("") }
    var tokenDecryptPass by remember { mutableStateOf("") }

    var newPin by remember { mutableStateOf("") }
    var showPinChars by remember { mutableStateOf(false) }
    var lockApp by remember(appState.lockAppLaunch) { mutableStateOf(appState.lockAppLaunch) }
    var lockJournal by remember(appState.lockJournal) { mutableStateOf(appState.lockJournal) }
    var lockUrges by remember(appState.lockUrges) { mutableStateOf(appState.lockUrges) }
    var lockReviews by remember(appState.lockReviews) { mutableStateOf(appState.lockReviews ?: false) }
    val biometricHardwareAvailable = remember(context) { BiometricAuthHelper.canAuthenticate(context) }
    val prefs by viewModel.prefs.collectAsState()
    var biometricEnabled by remember(appState.biometricUnlockEnabled, prefs.biometricUnlockEnabled) {
        mutableStateOf(appState.biometricUnlockEnabled == true || prefs.biometricUnlockEnabled)
    }

    var resetConfirmInput by remember { mutableStateOf("") }

    ScreenSecurityEffect(secure = subTab == "pin" || subTab == "reset")

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportSafBackupToUri(uri) }

    val exportMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri -> if (uri != null) viewModel.exportMarkdownSummaryToUri(uri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.previewSafImportFromUri(uri) }

    val exportScbLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri -> if (uri != null) viewModel.exportEncryptedArchiveToUri(uri, archivePassphrase) }

    val importScbLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.previewEncryptedArchiveFromUri(uri, archivePassphrase) }

    val inventory = remember(appState) { BackupEngine.getAppStateInventory(appState) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        // Header banner
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        "Data Safeguards & Privacy Fortress",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        "Sovereign local backup, encrypted .scb archives, PIN + biometric lock & atomic snapshots.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                CairnTagBadge(
                    text = "100% Offline",
                    tint = style.ok,
                    background = style.okSoft,
                    border = style.ok.copy(alpha = 0.4f)
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "backup" to "Backup & Export",
                    "restore" to "Safe Restore",
                    "archive" to "Encrypted Vault",
                    "pin" to "PIN & Biometrics",
                    "reset" to "Data Hygiene"
                ).forEach { (id, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = subTab == id,
                        onClick = { subTab = id }
                    )
                }
            }
        }

        when (subTab) {
            "backup" -> {
                CairnCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FULL SNAPSHOT EXPORT", style = CairnSectionKicker, color = style.text2)
                            Text("Timestamped, checksummed JSON & human-readable Markdown summary.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                        CairnTagBadge(text = String.format("%.1f KB", inventory.estimatedSizeBytes / 1024.0))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnPrimaryButton(
                            onClick = { exportJsonLauncher.launch("cairn-backup-${DateTimeUtils.todayStr()}.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(CairnIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download JSON")
                        }
                        CairnSecondaryButton(
                            onClick = {
                                scope.launch {
                                    val json = viewModel.buildExportJsonForClipboard()
                                    clipboard.setText(AnnotatedString(json))
                                    viewModel.showToast("JSON backup copied to clipboard")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy JSON")
                        }
                    }
                    CairnSecondaryButton(
                        onClick = { exportMarkdownLauncher.launch("cairn-system-report-${DateTimeUtils.todayStr()}.md") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.FileText, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download System Summary (.md)")
                    }
                }

                // 8-tile Local Database Inventory
                CairnCard {
                    Text("LOCAL DATABASE INVENTORY", style = CairnSectionKicker, color = style.text2)
                    val tiles = listOf(
                        "Connected Tasks" to inventory.tasksCount,
                        "Life Goals" to inventory.goalsCount,
                        "Active Habits" to inventory.habitsCount,
                        "Time Blocks" to inventory.timeBlocksCount,
                        "Workout Logs" to inventory.workoutsCount,
                        "Reading Logs" to inventory.readingSessionsCount,
                        "Journal Entries" to inventory.journalEntriesCount,
                        "Period Reviews" to inventory.reviewsCount
                    )
                    tiles.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (label, count) ->
                                CairnSunkenBox(modifier = Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = style.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(count.toString(), style = MaterialTheme.typography.titleMedium, fontFamily = CairnMonoFamily, fontWeight = FontWeight.SemiBold, color = style.text)
                                }
                            }
                        }
                    }
                    if (onOpenPlugins != null) {
                        CairnSecondaryButton(
                            onClick = onOpenPlugins,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Puzzle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Isolated Plugin Backups & Builder")
                        }
                    }
                }
            }

            "restore" -> {
                // Multi-Slot Snapshot Vault
                CairnCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MULTI-SLOT SNAPSHOT VAULT", style = CairnSectionKicker, color = style.text2)
                            Text("Up to 10 on-device checkpoints with instant restore.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                        CairnTagBadge(text = "${appState.snapshots.size} / 10 slots", isEmber = appState.snapshots.isNotEmpty())
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = snapshotLabel,
                            onValueChange = { snapshotLabel = it },
                            label = { Text("Checkpoint label") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.createManualSnapshot(snapshotLabel)
                                snapshotLabel = ""
                            }
                        ) { Text("Save") }
                    }
                    if (appState.snapshots.isEmpty()) {
                        CairnSunkenBox {
                            Text("No local snapshot checkpoints recorded yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                    } else {
                        appState.snapshots.forEach { snap ->
                            val stamp = remember(snap.timestamp) {
                                runCatching {
                                    Instant.ofEpochMilli(snap.timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()
                                        .let { "${it.toLocalDate()} %02d:%02d".format(it.hour, it.minute) }
                                }.getOrElse { "" }
                            }
                            CairnSunkenBox {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(snap.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                                        Text(
                                            "Lv.${snap.level} · ${snap.xp} XP · ${snap.skillsCount} skills · $stamp",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            color = style.text2
                                        )
                                    }
                                    CairnSecondaryButton(onClick = { viewModel.restoreLocalSnapshot(snap.id) }) {
                                        Text("Restore")
                                    }
                                }
                            }
                        }
                    }
                }

                // Safe JSON Import & Pre-Commit Diff
                CairnCard {
                    Text("SAFE BACKUP INGESTION (v20–v25)", style = CairnSectionKicker, color = style.text2)
                    Text("Load a JSON file or paste backup content to inspect collection diffs before overwriting.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    CairnPrimaryButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose .json Backup File")
                    }
                    OutlinedTextField(
                        value = pastedJson,
                        onValueChange = { pastedJson = it },
                        label = { Text("Or paste JSON backup payload") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CairnSecondaryButton(
                        onClick = { viewModel.previewPastedBackupJson(pastedJson) },
                        enabled = pastedJson.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Validate Pasted JSON") }

                    val currentPreview = preview
                    if (currentPreview != null) {
                        CairnSunkenBox(borderColor = if (currentPreview.valid) style.ok else style.danger) {
                            if (!currentPreview.valid) {
                                Text("Validation Error: ${currentPreview.error}", color = style.danger, style = MaterialTheme.typography.bodySmall)
                            } else {
                                Text("Verified: ${currentPreview.sourceFormat}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.ok)
                                currentPreview.inventoryDiff.forEach { d ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(d.label, style = MaterialTheme.typography.labelSmall, color = style.text2)
                                        Text(
                                            "${d.current} -> ${d.incoming}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = CairnMonoFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = restoreConfirmInput,
                                    onValueChange = { restoreConfirmInput = it },
                                    label = { Text("Type RESTORE to apply incoming state") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    CairnPrimaryButton(
                                        onClick = {
                                            viewModel.commitPendingImport()
                                            restoreConfirmInput = ""
                                            pastedJson = ""
                                        },
                                        enabled = restoreConfirmInput.trim().equals("RESTORE", ignoreCase = true),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Commit & Restore") }
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.dismissPendingImport()
                                            restoreConfirmInput = ""
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Cancel") }
                                }
                            }
                        }
                    }

                    if (preImportRestorePointMs != null) {
                        val rpTime = Instant.ofEpochMilli(preImportRestorePointMs!!)
                            .atZone(ZoneId.systemDefault())
                            .toLocalTime()
                            .let { "%02d:%02d".format(it.hour, it.minute) }
                        CairnSunkenBox {
                            Text("Pre-import safety checkpoint saved ($rpTime)", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.text)
                            CairnSecondaryButton(
                                onClick = { viewModel.restoreLastPreImportSnapshot() },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Restore Pre-Import Checkpoint") }
                        }
                    }
                }
            }

            "archive" -> {
                CairnCard {
                    Text("ENCRYPTED ARCHIVE (.scb) & SYNC TOKEN", style = CairnSectionKicker, color = style.text2)
                    Text(
                        "Authenticated AES-256-GCM + 600k PBKDF2 zero-knowledge encryption on device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = archivePassphrase,
                        onValueChange = { archivePassphrase = it },
                        label = { Text("Archive Passphrase (min 6 chars for .scb)") },
                        visualTransformation = if (showArchiveChars) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showArchiveChars = !showArchiveChars }) {
                                Icon(
                                    imageVector = if (showArchiveChars) CairnIcons.Check else CairnIcons.Lock,
                                    contentDescription = if (showArchiveChars) "Hide passphrase" else "Show passphrase",
                                    tint = style.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnPrimaryButton(
                            onClick = { exportScbLauncher.launch("cairn-backup-${DateTimeUtils.todayStr()}.scb") },
                            enabled = archivePassphrase.length >= 6,
                            modifier = Modifier.weight(1f)
                        ) { Text("Export .scb") }
                        CairnSecondaryButton(
                            onClick = { importScbLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
                            enabled = archivePassphrase.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) { Text("Import .scb") }
                    }

                    HorizontalDivider(color = style.line)

                    Text("AIR-GAPPED CROSS-DEVICE SYNC TOKEN", style = CairnSectionKicker, color = style.text2)
                    CairnPrimaryButton(
                        onClick = { viewModel.generateEncryptedSyncToken(archivePassphrase) },
                        enabled = archivePassphrase.length >= 4,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Generate Encrypted Sync Token") }

                    if (syncToken.isNotBlank()) {
                        CairnSunkenBox {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    syncToken.take(56) + "...",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.ok,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(syncToken))
                                        viewModel.showToast("Encrypted token copied")
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(CairnIcons.Copy, contentDescription = "Copy Token", tint = style.text, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = pasteToken,
                        onValueChange = { pasteToken = it },
                        label = { Text("Paste Sync Token from other device") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tokenDecryptPass,
                        onValueChange = { tokenDecryptPass = it },
                        label = { Text("Token Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.restoreFromEncryptedSyncToken(pasteToken, tokenDecryptPass)
                            pasteToken = ""
                            tokenDecryptPass = ""
                        },
                        enabled = pasteToken.isNotBlank() && tokenDecryptPass.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Decrypt & Restore Token") }
                }
            }

            "pin" -> {
                CairnCard {
                    Text("PBKDF2 PIN & BIOMETRIC VAULT LOCK", style = CairnSectionKicker, color = style.text2)
                    Text(
                        if (appState.pinLockEnabled) {
                            "PIN Lock is ACTIVE (salted PBKDF2-HMAC-SHA256) with cooldown lockout and screenshot hiding."
                        } else {
                            "Configure a 4-digit PIN to guard launch, private reflections, urge records, and reviews."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter(Char::isDigit).take(4) },
                        label = { Text("4-Digit PIN (leave blank + Save to disable)") },
                        visualTransformation = if (showPinChars) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPinChars = !showPinChars }) {
                                Icon(
                                    imageVector = CairnIcons.Lock,
                                    contentDescription = if (showPinChars) "Hide PIN" else "Show PIN",
                                    tint = style.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Lock App Launch", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = lockApp, onCheckedChange = { lockApp = it }, contentDescriptionLabel = "Lock App Launch")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Lock Journal & Daily Reflections", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = lockJournal, onCheckedChange = { lockJournal = it }, contentDescriptionLabel = "Lock Journal")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Lock Urge Surfing History", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = lockUrges, onCheckedChange = { lockUrges = it }, contentDescriptionLabel = "Lock Urge Surfing")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Lock Weekly & Monthly Reviews", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = lockReviews, onCheckedChange = { lockReviews = it }, contentDescriptionLabel = "Lock Reviews")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Unlock with Biometrics", style = MaterialTheme.typography.bodySmall, color = style.text)
                            if (!biometricHardwareAvailable) {
                                Text("Set up fingerprint or face unlock in Android settings to enable.", style = MaterialTheme.typography.labelSmall, color = style.text2)
                            }
                        }
                        if (biometricHardwareAvailable) {
                            CairnSwitch(checked = biometricEnabled, onCheckedChange = { biometricEnabled = it }, contentDescriptionLabel = "Biometric Unlock")
                        } else {
                            CairnTagBadge(text = "Unavailable")
                        }
                    }
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.savePinConfiguration(
                                rawPin = newPin,
                                lockAppLaunch = lockApp,
                                lockJournal = lockJournal,
                                lockUrges = lockUrges,
                                lockReviews = lockReviews,
                                biometricEnabled = biometricEnabled && biometricHardwareAvailable
                            )
                            newPin = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (newPin.length == 4) "Save 4-Digit PIN Lock" else "Disable PIN Lock")
                    }
                }
            }

            "reset" -> {
                val placeholderCount = remember(appState) { AnalyticsAndReviewEngine.countPlaceholderItems(appState) }
                CairnCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("DATA HYGIENE", style = CairnSectionKicker, color = style.text2)
                        CairnTagBadge(text = "$placeholderCount found", isEmber = placeholderCount > 0)
                    }
                    Text("Remove any placeholder, sample, or test items without losing your personal records.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    CairnSecondaryButton(
                        onClick = { viewModel.clearDemoAndPlaceholders() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clear Placeholder/Sample Items")
                    }
                }

                CairnCard(borderColor = style.danger) {
                    Text("DESTRUCTIVE FACTORY PURGE", style = CairnSectionKicker, color = style.danger)
                    Text(
                        "Permanently resets all local tasks, goals, habits, workouts, and reflections back to clean defaults.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = resetConfirmInput,
                        onValueChange = { resetConfirmInput = it },
                        label = { Text("Type RESET to unlock factory purge") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.performFactoryReset()
                            resetConfirmInput = ""
                        },
                        enabled = resetConfirmInput.trim().equals("RESET", ignoreCase = false),
                        containerColor = style.danger,
                        contentColor = style.onPrimary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.AlertTriangle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Permanently Purge Workspace")
                    }
                }
            }
        }
    }
}

@Composable
fun RewardShopPanel(
    viewModel: SanctuaryViewModel,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()

    CairnCard(modifier = modifier) {
        Text("CARROT COIN REWARD SHOP", style = CairnSectionKicker, color = style.text2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Balance: ${appState.coins} 🪙",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = CairnMonoFamily,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(CairnIcons.ShieldCheck, contentDescription = null, tint = style.emberText, modifier = Modifier.size(18.dp))
                Text(
                    "Rest Shields: ${appState.restDayTokens}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = CairnMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
            }
        }
        CairnPrimaryButton(
            onClick = { viewModel.buyRestDayShield(15) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(CairnIcons.ShieldCheck, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Buy Rest-Day Shield Token (15 Coins)")
        }
        if (appState.rewardShop.isEmpty()) {
            CairnSunkenBox {
                Text("No custom rewards configured yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
            }
        } else {
            appState.rewardShop.forEach { rw ->
                CairnSunkenBox {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = CairnIcons.forEmojiOrKey(rw.icon),
                                    contentDescription = null,
                                    tint = style.emberText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    rw.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                            }
                            Text(
                                "Redeemed ${rw.redeemedCount ?: 0} times",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                        }
                        CairnSecondaryButton(onClick = { viewModel.redeemReward(rw.id) }) {
                            Icon(CairnIcons.Coins, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${rw.cost}", fontFamily = CairnMonoFamily)
                        }
                    }
                }
            }
        }
    }
}
