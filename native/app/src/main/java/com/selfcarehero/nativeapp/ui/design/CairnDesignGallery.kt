package com.selfcarehero.nativeapp.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.ui.components.CairnActionPanel
import com.selfcarehero.nativeapp.ui.components.CairnBannerTone
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDestructiveButton
import com.selfcarehero.nativeapp.ui.components.CairnEmptyState
import com.selfcarehero.nativeapp.ui.components.CairnIconButton
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnMetadataRow
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnResourceRow
import com.selfcarehero.nativeapp.ui.components.CairnSearchField
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatusBanner
import com.selfcarehero.nativeapp.ui.components.CairnStatusDot
import com.selfcarehero.nativeapp.ui.components.CairnStatusTone
import com.selfcarehero.nativeapp.ui.components.CairnTextButton
import com.selfcarehero.nativeapp.ui.components.CairnTextField
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme

/**
 * Internal-only design-system catalog and Compose preview fixtures for validating
 * Cairn's hybrid Editorial Calm primitives across light/dark, narrow (360dp), expanded (840dp),
 * long text, and large font scale (1.5x).
 *
 * Intentionally NOT registered in MainActivity or production navigation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CairnDesignGalleryContent(
    longCopyMode: Boolean = false
) {
    val style = LocalSanctuaryStyle.current
    var query by remember { mutableStateOf("") }
    var draft by remember {
        mutableStateOf(
            if (longCopyMode) {
                "Steady daily work across health, craft, learning, and rest without chasing perfection or noisy dashboards."
            } else {
                "Small stones, steady days."
            }
        )
    }
    var selectedChip by remember { mutableStateOf("overview") }

    Surface(color = style.bg) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(style.bg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = style.screenHorizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CairnSectionTitle(
                title = if (longCopyMode) {
                    "Editorial Calm Hybrid Design System Reference Catalog"
                } else {
                    "Design System Catalog"
                },
                subtitle = "Single token source · 48dp targets · Nocturne dark discipline",
                categoryKey = "systems"
            )

            CairnCard {
                CairnSectionTitle(title = "Buttons", categoryKey = "deep-work")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(onClick = {}) { Text("Primary") }
                    CairnPrimaryButton(onClick = {}, loading = true) { Text("Saving") }
                    CairnSecondaryButton(onClick = {}) { Text("Secondary") }
                    CairnTextButton(onClick = {}) { Text("Tertiary") }
                    CairnDestructiveButton(onClick = {}) { Text("Remove") }
                    CairnIconButton(
                        icon = CairnIcons.Plus,
                        contentDescription = "Add item",
                        onClick = {}
                    )
                }
            }

            CairnCard {
                CairnSectionTitle(title = "Inputs & Selection", categoryKey = "learning")
                CairnSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search tasks, goals, lessons…"
                )
                CairnTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = "Core Direction Statement",
                    helperText = "Shown calmly inside your You workspace.",
                    singleLine = false,
                    minLines = 3
                )
                CairnTextField(
                    value = "",
                    onValueChange = {},
                    label = "Validation Example",
                    errorText = "Enter at least one clear next step."
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("overview" to "Overview", "plan" to "Plan", "learn" to "Learn").forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = selectedChip == id,
                            onClick = { selectedChip = id },
                            isEmberHighlight = selectedChip == id
                        )
                    }
                }
            }

            CairnCard {
                CairnSectionTitle(title = "Status & Rows", categoryKey = "rest")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnStatusDot(label = "Planned", tone = CairnStatusTone.PLANNED)
                    CairnStatusDot(label = "Active", tone = CairnStatusTone.ACTIVE)
                    CairnStatusDot(label = "Done", tone = CairnStatusTone.COMPLETED)
                    CairnStatusDot(label = "Check", tone = CairnStatusTone.WARN)
                    CairnStatusDot(label = "Blocked", tone = CairnStatusTone.DANGER)
                }
                CairnMetadataRow(label = "Completed today", value = "4 / 5", showDivider = true)
                CairnMetadataRow(label = "Focus minutes", value = "75m", valueColor = style.canopy)
                CairnResourceRow(
                    title = if (longCopyMode) {
                        "Deep Work Practice Guide — Long-Horizon Attention & Calm Recovery"
                    } else {
                        "Deep Work Guide"
                    },
                    subtitle = "Book · Saved in Learn & Vault",
                    typeLabel = "Book",
                    statusLabel = "Active",
                    statusTone = CairnStatusTone.ACTIVE,
                    onClick = {},
                    showDivider = false
                )
            }

            CairnStatusBanner(
                title = "Info",
                message = "Semantic info token remains distinct from warning and danger.",
                tone = CairnBannerTone.INFO
            )
            CairnStatusBanner(
                title = "Loading",
                message = "Restoring encrypted workspace snapshot…",
                tone = CairnBannerTone.LOADING
            )
            CairnStatusBanner(
                title = "Backup verification warning",
                message = "Your existing workspace remains untouched until checksum passes.",
                tone = CairnBannerTone.WARN
            )
            CairnEmptyState(
                title = "No saved notes yet",
                message = "Capture a concise reflection to begin building your personal archive.",
                action = {
                    CairnSecondaryButton(onClick = {}) { Text("Add first note") }
                }
            )
            CairnActionPanel(
                contextText = "One clear next action keeps focus calm.",
                secondaryLabel = "Later",
                onSecondaryClick = {},
                primaryLabel = "Start session",
                onPrimaryClick = {}
            )
            Text(
                text = "Internal preview only — excluded from production routes.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text3
            )
        }
    }
}

@Preview(name = "Light Compact 360dp", widthDp = 360, heightDp = 1280)
@Composable
private fun PreviewDesignGalleryLightCompact() {
    SelfCareHeroNativeTheme(isDarkMode = false) {
        CairnDesignGalleryContent()
    }
}

@Preview(name = "Dark Compact 360dp", widthDp = 360, heightDp = 1280)
@Composable
private fun PreviewDesignGalleryDarkCompact() {
    SelfCareHeroNativeTheme(isDarkMode = true) {
        CairnDesignGalleryContent()
    }
}

@Preview(name = "Light Long Text + 1.5x Font", widthDp = 360, heightDp = 1480, fontScale = 1.5f)
@Composable
private fun PreviewDesignGalleryLargeFontLongText() {
    SelfCareHeroNativeTheme(isDarkMode = false) {
        CairnDesignGalleryContent(longCopyMode = true)
    }
}

@Preview(name = "Dark Expanded 840dp", widthDp = 840, heightDp = 1100)
@Composable
private fun PreviewDesignGalleryDarkExpanded() {
    SelfCareHeroNativeTheme(isDarkMode = true) {
        CairnDesignGalleryContent()
    }
}
