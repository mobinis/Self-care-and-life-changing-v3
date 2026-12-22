package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@Composable
fun VaultHubScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val pinLocked = appState.pinLockEnabled

    val journalCount = remember(appState.jr) { appState.jr.size }
    val learnedCount = remember(appState.learnedItems) { appState.learnedItems.orEmpty().size }
    val mindMapCount = remember(appState.nodes) { appState.nodes.size }
    val atlasCount = remember(appState.lifeAtlasItems) { appState.lifeAtlasItems.orEmpty().size }
    val restPal = style.categoryPalette("rest")

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "vault-stats") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnStatPill(
                    label = "Journal",
                    value = if (pinLocked) "Locked" else "$journalCount",
                    categoryKey = "rest",
                    icon = CairnIcons.FileText,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Notes",
                    value = "$learnedCount",
                    categoryKey = "learning",
                    icon = CairnIcons.BookOpen,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Nodes",
                    value = "$mindMapCount",
                    categoryKey = "systems",
                    icon = CairnIcons.Layers,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Journal & Reflections (privacy-first: never leak journal snippets in Vault preview)
        item(key = "vault-journal-hero") {
            CairnCard(borderColor = restPal.border) {
                CairnSectionTitle(
                    title = "Journal & Reflections",
                    subtitle = "Private daily logs, mood check-ins & weekly reviews",
                    categoryKey = "rest",
                    icon = CairnIcons.FileText
                )
                if (pinLocked) {
                    CairnSunkenBox {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CairnIcons.Lock,
                                contentDescription = null,
                                tint = style.text2,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Protected by App Lock. Entry previews are hidden here for privacy.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }
                } else {
                    Text(
                        text = "$journalCount local reflection record(s) stored privately on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                CairnPrimaryButton(
                    onClick = { onNavigate(SanctuaryRoute.REFLECT) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Journal & Reflect")
                }
            }
        }

        item(key = "vault-archives-heading") {
            Text(
                text = "Personal Knowledge & Records",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .semantics { heading() }
            )
        }

        item(key = "vault-archives-list") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultDestinationRow(
                    title = "Things I Learned & Fieldbook",
                    subtitle = "Saved insights, quotes, playbooks & concept notes",
                    badge = "$learnedCount notes",
                    icon = CairnIcons.BookOpen,
                    categoryKey = "learning",
                    onClick = { onNavigateGrowth(GrowthHub.THINGS_LEARNED) }
                )
                VaultDestinationRow(
                    title = "Mind Map & Structure",
                    subtitle = "Hierarchical pillars, habits & connected concepts",
                    badge = "$mindMapCount nodes",
                    icon = CairnIcons.Layers,
                    categoryKey = "systems",
                    onClick = { onNavigateGrowth(GrowthHub.MINDMAP) }
                )
                VaultDestinationRow(
                    title = "Life Atlas Records",
                    subtitle = "Personal records, metrics, essentials & inventories",
                    badge = "$atlasCount items",
                    icon = CairnIcons.FolderOpen,
                    categoryKey = "deep-work",
                    onClick = { onNavigateGrowth(GrowthHub.LIFE_ATLAS) }
                )
                VaultDestinationRow(
                    title = "Urge Surfing & Calm Reset",
                    subtitle = "Private wave timer & grounding notes",
                    badge = "Calm tool",
                    icon = CairnIcons.ShieldCheck,
                    categoryKey = "health",
                    onClick = { onNavigate(SanctuaryRoute.URGE) }
                )
            }
        }

        item(key = "vault-privacy-note") {
            CairnSunkenBox {
                Text(
                    text = "Local-first storage: Your journal, fieldbook, mind map, and Life Atlas stay on your device unless you explicitly export a backup.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }
    }
}

@Composable
private fun VaultDestinationRow(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    categoryKey: String,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = pal.ink,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CairnTagBadge(text = badge, tint = pal.ink, background = pal.soft, border = pal.border)
        }
    }
}
