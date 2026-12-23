package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.BottomNavGroupId
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

internal fun categoryKeyForGrowthHub(hub: GrowthHub): String = when (hub) {
    GrowthHub.BODY -> "health"
    GrowthHub.LIBRARY, GrowthHub.THINGS_LEARNED, GrowthHub.RECALL, GrowthHub.MINDMAP, GrowthHub.EXPLORATION -> "learning"
    GrowthHub.VIRTUES -> "relationships"
    GrowthHub.STUDIO -> "rest"
    GrowthHub.LAB, GrowthHub.ROADMAP, GrowthHub.COMPOUNDING -> "deep-work"
    GrowthHub.LIFE_ATLAS, GrowthHub.DOMAINS, GrowthHub.SYSTEMS -> "systems"
}

internal fun iconForGrowthHub(hub: GrowthHub): ImageVector = when (hub) {
    GrowthHub.DOMAINS -> CairnIcons.Globe
    GrowthHub.SYSTEMS -> CairnIcons.SlidersHorizontal
    GrowthHub.THINGS_LEARNED -> CairnIcons.Sparkles
    GrowthHub.ROADMAP -> CairnIcons.Compass
    GrowthHub.MINDMAP -> CairnIcons.Sprout
    GrowthHub.BODY -> CairnIcons.Dumbbell
    GrowthHub.STUDIO -> CairnIcons.Flame
    GrowthHub.LAB -> CairnIcons.Target
    GrowthHub.RECALL -> CairnIcons.Brain
    GrowthHub.LIBRARY -> CairnIcons.BookOpen
    GrowthHub.EXPLORATION -> CairnIcons.Lightbulb
    GrowthHub.COMPOUNDING -> CairnIcons.TrendingUp
    GrowthHub.VIRTUES -> CairnIcons.Scale
    GrowthHub.LIFE_ATLAS -> CairnIcons.LayoutGrid
}

private fun sanctuaryRouteForOwner(group: BottomNavGroupId): SanctuaryRoute = when (group) {
    BottomNavGroupId.PLAN -> SanctuaryRoute.PLAN
    BottomNavGroupId.LEARN -> SanctuaryRoute.LEARN
    BottomNavGroupId.VAULT -> SanctuaryRoute.VAULT
    BottomNavGroupId.YOU -> SanctuaryRoute.YOU
    BottomNavGroupId.TODAY -> SanctuaryRoute.TODAY
}

private fun labelForOwnerGroup(group: BottomNavGroupId): String = when (group) {
    BottomNavGroupId.PLAN -> "Plan"
    BottomNavGroupId.LEARN -> "Learn"
    BottomNavGroupId.VAULT -> "Vault"
    BottomNavGroupId.YOU -> "You"
    BottomNavGroupId.TODAY -> "Today"
}

/**
 * Low-density canonical header for legacy GrowthHub screens.
 * Replaces the always-expanded 3-tier Growth pillar/sub-tab/shortcut bar with:
 * - clear hub identity + 1-tap jump to the owning primary destination (Plan/Learn/Vault/You)
 * - progressive disclosure directory ("All 14 areas") grouped by primary destination.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GrowthNavigationHeaderCard(
    selectedHub: GrowthHub,
    activeFieldbookCount: Int,
    screenTimeCount: Int,
    relationshipsCount: Int,
    playerLevel: Int,
    radarDimensionsCount: Int,
    onSelectHub: (GrowthHub) -> Unit,
    onNavigate: (SanctuaryRoute) -> Unit,
    onOpenFieldbook: () -> Unit,
    onOpenLabTab: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val hubMeta = remember(selectedHub) { TodayNavigationEngine.resolveGrowthHubMeta(selectedHub.id) }
    val ownerAction = remember(selectedHub) { TodayNavigationEngine.resolveGrowthHubOwnerAction(selectedHub.id) }
    val hubCategoryKey = remember(selectedHub) { categoryKeyForGrowthHub(selectedHub) }
    val groupedHubs = remember {
        TodayNavigationEngine.listGrowthHubIdsByOwner().mapNotNull { (group, hubIds) ->
            val hubs = hubIds.mapNotNull { id -> GrowthHub.entries.firstOrNull { it.id == id } }
            if (hubs.isEmpty()) null else group to hubs
        }
    }
    var directoryExpanded by rememberSaveable { mutableStateOf(false) }

    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                CategoryIconTile(category = hubCategoryKey, size = CategoryTileSize.MD)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hubMeta.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = style.displayFontFamily
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${ownerAction.ownerLabel} · ${ownerAction.sectionHint}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            CairnSelectChip(
                label = if (directoryExpanded) "Hide areas" else "All 14 areas",
                selected = directoryExpanded,
                onClick = { directoryExpanded = !directoryExpanded },
                categoryKey = hubCategoryKey
            )
        }

        // Single calm action row: canonical owner return + contextual Fieldbook link when relevant
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSecondaryButton(
                onClick = { onNavigate(sanctuaryRouteForOwner(ownerAction.navGroup)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics {
                        contentDescription = "${ownerAction.actionLabel} workspace"
                    }
            ) {
                Icon(
                    imageVector = CairnIcons.ChevronLeft,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(ownerAction.actionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (ownerAction.navGroup == BottomNavGroupId.VAULT) {
                CairnSelectChip(
                    label = if (activeFieldbookCount > 0) "Fieldbook ($activeFieldbookCount)" else "Fieldbook",
                    selected = false,
                    onClick = onOpenFieldbook,
                    categoryKey = "joy"
                )
            }
        }

        if (directoryExpanded) {
            CairnEditorialDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                groupedHubs.forEach { (group, hubs) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Owned by ${labelForOwnerGroup(group)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            hubs.forEach { hub ->
                                CairnSelectChip(
                                    label = hub.label,
                                    selected = selectedHub == hub,
                                    onClick = {
                                        onSelectHub(hub)
                                        directoryExpanded = false
                                    },
                                    categoryKey = categoryKeyForGrowthHub(hub)
                                )
                            }
                        }
                    }
                }

                CairnEditorialDivider()
                Text(
                    text = "Quick tools",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (ownerAction.navGroup != BottomNavGroupId.VAULT) {
                        CairnSelectChip(
                            label = if (activeFieldbookCount > 0) "Fieldbook ($activeFieldbookCount)" else "Fieldbook",
                            selected = false,
                            onClick = {
                                directoryExpanded = false
                                onOpenFieldbook()
                            },
                            categoryKey = "joy"
                        )
                    }
                    CairnSelectChip(
                        label = "Wellbeing ($screenTimeCount)",
                        selected = false,
                        onClick = {
                            directoryExpanded = false
                            onOpenLabTab("digital")
                        },
                        categoryKey = "rest"
                    )
                    CairnSelectChip(
                        label = "Relationships ($relationshipsCount)",
                        selected = false,
                        onClick = {
                            directoryExpanded = false
                            onOpenLabTab("impact")
                        },
                        categoryKey = "relationships"
                    )
                    CairnSelectChip(
                        label = "Lv.$playerLevel · $radarDimensionsCount pillars",
                        selected = false,
                        onClick = {
                            directoryExpanded = false
                            onOpenLabTab("milestones")
                        },
                        categoryKey = "deep-work"
                    )
                }
            }
        }
    }
}
