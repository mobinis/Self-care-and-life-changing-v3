package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookChapter
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CompoundingMetric
import com.selfcarehero.nativeapp.domain.CourseAndLearningProgressionEngine
import com.selfcarehero.nativeapp.domain.CourseItem
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.ExplorationSubtask
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.GrowthScienceEngine
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.ResearchQuestion
import com.selfcarehero.nativeapp.domain.SavedResource
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.TransformationCycle
import com.selfcarehero.nativeapp.domain.TransformationDomain
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.ui.*
import com.selfcarehero.nativeapp.ui.components.BoundIsolatedHostSlotSection
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnEmptyState
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSearchField
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSlider
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnStatusDot
import com.selfcarehero.nativeapp.ui.components.CairnStatusTone
import com.selfcarehero.nativeapp.ui.components.CairnSubTabBar
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class GrowthPillar(
    val label: String,
    val categoryKey: String,
    val icon: ImageVector,
    val hubs: List<GrowthHub>
) {
    ATLAS_SYSTEMS(
        label = "Atlas & Systems",
        categoryKey = "systems",
        icon = CairnIcons.SlidersHorizontal,
        hubs = listOf(
            GrowthHub.LIFE_ATLAS,
            GrowthHub.SYSTEMS,
            GrowthHub.DOMAINS,
            GrowthHub.MINDMAP,
            GrowthHub.COMPOUNDING
        )
    ),
    GOALS_STUDIO(
        label = "Goals & Studio",
        categoryKey = "deep-work",
        icon = CairnIcons.Compass,
        hubs = listOf(
            GrowthHub.ROADMAP,
            GrowthHub.LAB,
            GrowthHub.STUDIO,
            GrowthHub.EXPLORATION
        )
    ),
    LEARN_LIBRARY(
        label = "Learn & Library",
        categoryKey = "learning",
        icon = CairnIcons.BookOpen,
        hubs = listOf(
            GrowthHub.LIBRARY,
            GrowthHub.RECALL,
            GrowthHub.THINGS_LEARNED
        )
    ),
    BODY_MOVEMENT(
        label = "Body & Care",
        categoryKey = "health",
        icon = CairnIcons.Dumbbell,
        hubs = listOf(
            GrowthHub.BODY,
            GrowthHub.VIRTUES
        )
    )
}

private fun categoryKeyForGrowthHub(hub: GrowthHub): String = when (hub) {
    GrowthHub.BODY -> "health"
    GrowthHub.LIBRARY, GrowthHub.THINGS_LEARNED, GrowthHub.RECALL, GrowthHub.MINDMAP, GrowthHub.EXPLORATION -> "learning"
    GrowthHub.VIRTUES -> "relationships"
    GrowthHub.STUDIO -> "rest"
    GrowthHub.LAB, GrowthHub.ROADMAP, GrowthHub.COMPOUNDING -> "deep-work"
    GrowthHub.LIFE_ATLAS, GrowthHub.DOMAINS, GrowthHub.SYSTEMS -> "systems"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrowthScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val systemsSlotContributions by viewModel.systemsSlotContributions.collectAsState()
    val growthSlotContributions by viewModel.growthSlotContributions.collectAsState()
    val selectedHub by viewModel.selectedGrowthHub.collectAsState()
    val isStateLoading by viewModel.isStateLoading.collectAsState()
    val stateLoadError by viewModel.stateLoadError.collectAsState()
    val today = remember { DateTimeUtils.todayStr() }
    val prog = remember(appState.ev) { XpAndStreakEngine.computeProgression(appState.ev) }
    val radar = remember(appState) { AnalyticsAndReviewEngine.computeMultiAxisPillarRadar(appState, days = 30) }

    var skillEditorTarget by remember { mutableStateOf<Pair<NodeItem?, String>?>(null) }

    val activePillar = remember(selectedHub) {
        GrowthPillar.entries.firstOrNull { selectedHub in it.hubs } ?: GrowthPillar.ATLAS_SYSTEMS
    }
    val hubMeta = remember(selectedHub) { TodayNavigationEngine.resolveGrowthHubMeta(selectedHub.id) }
    val hubCategoryKey = remember(selectedHub) { categoryKeyForGrowthHub(selectedHub) }
    val activeFieldbookCount = appState.fieldbookGuides.orEmpty().count { !it.archived }

    val pillarTabs = remember {
        GrowthPillar.entries.map { pillar ->
            CairnDomainTabItem(
                value = pillar,
                label = pillar.label,
                categoryKey = pillar.categoryKey,
                icon = pillar.icon
            )
        }
    }
    val subTabs = remember(activePillar) {
        activePillar.hubs.map { hub ->
            CairnDomainTabItem(
                value = hub,
                label = hub.label,
                categoryKey = categoryKeyForGrowthHub(hub),
                icon = iconForGrowthHub(hub)
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // 1. Clean 2-Level Domain Pillar + Sub-Tab Navigation Header
        item(key = "growth_navigation_header") {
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
                                text = hubMeta.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    CairnSelectChip(
                        label = if (activeFieldbookCount > 0) "Fieldbook ($activeFieldbookCount)" else "Fieldbook",
                        selected = false,
                        onClick = { viewModel.openFieldbook() },
                        categoryKey = "joy"
                    )
                }

                // Level-1 Color-Coded Domain Pillars
                CairnDomainTabStrip(
                    items = pillarTabs,
                    selectedValue = activePillar,
                    onSelect = { pillar ->
                        if (selectedHub !in pillar.hubs) {
                            pillar.hubs.firstOrNull()?.let { viewModel.selectGrowthHub(it) }
                        }
                    }
                )

                // Level-2 Color-Coded Hub Sub-Tabs inside the active pillar
                CairnSubTabBar(
                    items = subTabs,
                    selectedValue = selectedHub,
                    onSelect = { hub -> viewModel.selectGrowthHub(hub) }
                )

                // Compact quick jumps to Digital Wellbeing & Relationships Impact
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "wellbeing_shortcut") {
                        CairnSelectChip(
                            label = "Wellbeing (${appState.screenTimeSessions.size})",
                            selected = false,
                            onClick = { viewModel.openProgressionLabTab("digital") },
                            categoryKey = "rest"
                        )
                    }
                    item(key = "impact_shortcut") {
                        CairnSelectChip(
                            label = "Relationships & Impact (${appState.relationshipContacts.size})",
                            selected = false,
                            onClick = { viewModel.openProgressionLabTab("impact") },
                            categoryKey = "relationships"
                        )
                    }
                    item(key = "level_shortcut") {
                        CairnSelectChip(
                            label = "Lv.${prog.level} · ${radar.dimensions.size} pillars",
                            selected = false,
                            onClick = { viewModel.openProgressionLabTab("milestones") },
                            categoryKey = "deep-work"
                        )
                    }
                }
            }
        }

        // 3. Active Hub Body
        item {
            when (selectedHub) {
                GrowthHub.DOMAINS -> DomainsSkillsHubSection(
                    appState = appState,
                    today = today,
                    viewModel = viewModel,
                    onEditNode = { node, parentId -> skillEditorTarget = node to parentId },
                    onOpenMindMap = { viewModel.selectGrowthHub(GrowthHub.MINDMAP) }
                )
                GrowthHub.SYSTEMS -> Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
                    val synergy = remember(appState, today) {
                        GrowthScienceEngine.computeGrowthEcosystemSynergy(appState, today)
                    }
                    CairnCard {
                        CairnSectionTitle(
                            title = "Ecosystem Synergy",
                            subtitle = "Daily cross-hub harmony across habits, learning, and virtues",
                            categoryKey = "systems",
                            icon = CairnIcons.Sparkles,
                            badgeText = "${synergy.synergyScorePct}%"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnStatPill(
                                label = "Virtues",
                                value = "${synergy.virtuesUpheldToday}/13",
                                categoryKey = "relationships",
                                icon = CairnIcons.Scale,
                                modifier = Modifier.weight(1f)
                            )
                            CairnStatPill(
                                label = "Retention",
                                value = "${synergy.retentionIndexPct}%",
                                categoryKey = "learning",
                                icon = CairnIcons.Brain,
                                modifier = Modifier.weight(1f)
                            )
                            CairnStatPill(
                                label = "Long-Term",
                                value = "${synergy.avgCompoundingProgressPct}%",
                                categoryKey = "deep-work",
                                icon = CairnIcons.TrendingUp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "Journal ${synergy.journalCountToday} today · Due recall ${synergy.dueRecallCount} · Active cycles ${synergy.activeCyclesCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                CairnSelectChip(
                                    label = "Franklin Virtues",
                                    selected = false,
                                    onClick = { viewModel.selectGrowthHub(GrowthHub.VIRTUES) },
                                    categoryKey = "relationships"
                                )
                            }
                            item {
                                CairnSelectChip(
                                    label = "Compounding",
                                    selected = false,
                                    onClick = { viewModel.selectGrowthHub(GrowthHub.COMPOUNDING) },
                                    categoryKey = "deep-work"
                                )
                            }
                            item {
                                CairnSelectChip(
                                    label = "Journal Hub",
                                    selected = false,
                                    onClick = { onNavigate(SanctuaryRoute.REFLECT) },
                                    categoryKey = "rest"
                                )
                            }
                        }
                    }
                    LifeSystemsHubSection(
                        appState = appState,
                        today = today,
                        viewModel = viewModel,
                        isStateLoading = isStateLoading,
                        stateLoadError = stateLoadError,
                        onOpenBackups = { viewModel.setBackupHubOpen(true) },
                        onOpenToday = { onNavigate(SanctuaryRoute.TODAY) },
                        onOpenTimeBlocking = { onNavigate(SanctuaryRoute.TIME_BLOCK) }
                    )
                }
                GrowthHub.THINGS_LEARNED -> ThingsLearnedSm2HubSection(
                    appState = appState,
                    today = today,
                    viewModel = viewModel,
                    onNavigate = onNavigate
                )
                GrowthHub.ROADMAP -> RoadmapHubOverhaulSection(
                    appState = appState,
                    viewModel = viewModel,
                    onNavigate = onNavigate
                )
                GrowthHub.MINDMAP -> MindMapStudioSection(
                    appState = appState,
                    viewModel = viewModel,
                    onAddSkillForPillar = { pillarId -> skillEditorTarget = null to pillarId },
                    isStateLoading = isStateLoading,
                    stateLoadError = stateLoadError,
                    onOpenBackups = { viewModel.setBackupHubOpen(true) },
                    onNavigate = onNavigate
                )
                GrowthHub.BODY -> CalisthenicsWorkoutHubSection(appState = appState, viewModel = viewModel)
                GrowthHub.STUDIO -> TransformationStudioHubSection(
                    appState = appState,
                    viewModel = viewModel,
                    onNavigate = onNavigate
                )
                GrowthHub.LAB -> ProgressionLabOverhaulSection(
                    appState = appState,
                    viewModel = viewModel,
                    onNavigate = onNavigate
                )
                GrowthHub.RECALL -> FeynmanRecallHubSection(
                    appState = appState,
                    viewModel = viewModel,
                    isStateLoading = isStateLoading,
                    stateLoadError = stateLoadError,
                    onOpenBackups = { viewModel.setBackupHubOpen(true) }
                )
                GrowthHub.LIBRARY -> LibraryBooksAndVideosHubSection(
                    appState = appState,
                    viewModel = viewModel,
                    onNavigate = onNavigate
                )
                GrowthHub.EXPLORATION -> ExplorationsHubSection(
                    appState = appState,
                    viewModel = viewModel,
                    onNavigate = onNavigate
                )
                GrowthHub.COMPOUNDING -> CompoundingHubSection(
                    appState = appState,
                    today = today,
                    viewModel = viewModel,
                    onNavigate = onNavigate
                )
                GrowthHub.VIRTUES -> FranklinVirtuesHubSection(
                    appState = appState,
                    today = today,
                    viewModel = viewModel,
                    onNavigate = onNavigate
                )
                GrowthHub.LIFE_ATLAS -> LifeAtlasHubSection(
                    appState = appState,
                    today = today,
                    viewModel = viewModel,
                    onNavigate = onNavigate,
                    onSelectGrowthHub = { viewModel.selectGrowthHub(it) }
                )
            }
        }

        // 4. Phase 6 Tier-3 Error-Isolated Growth & Systems Contribution Slots
        val hasGrowthSlotContent = (selectedHub == GrowthHub.SYSTEMS && systemsSlotContributions.isNotEmpty()) ||
            (selectedHub != GrowthHub.SYSTEMS && growthSlotContributions.isNotEmpty())
        if (hasGrowthSlotContent) {
            item(key = "growth_plugin_slot") {
                if (selectedHub == GrowthHub.SYSTEMS) {
                    BoundIsolatedHostSlotSection(
                        slotId = PluginSlotId.SYSTEMS_SPECIALIST_HUB.id,
                        contributions = systemsSlotContributions,
                        viewModel = viewModel,
                        onNavigate = onNavigate
                    )
                } else {
                    BoundIsolatedHostSlotSection(
                        slotId = PluginSlotId.GROWTH_HUB.id,
                        contributions = growthSlotContributions,
                        viewModel = viewModel,
                        onNavigate = onNavigate
                    )
                }
            }
        }
    }

    skillEditorTarget?.let { (node, parentId) ->
        PillarOrSkillDialog(
            initial = node,
            defaultParentId = parentId,
            pillars = appState.nodes.filter { it.p == "0" },
            onDismiss = { skillEditorTarget = null },
            onSave = { updated -> viewModel.upsertNodeItem(updated) }
        )
    }
}

// === HUB 1: DOMAINS & PILLAR SKILLS TREE ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DomainsSkillsHubSection(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel,
    onEditNode: (NodeItem?, String) -> Unit,
    onOpenMindMap: () -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    var showArchived by remember { mutableStateOf(false) }
    var skillsViewMode by rememberSaveable { mutableStateOf("all") } // all | outline
    val expandedPillars = remember { mutableStateOf(setOf("learn", "build", "body", "mind")) }

    val pillars = remember(appState.nodes, showArchived) {
        appState.nodes.filter { it.p == "0" && (showArchived || it.isArchived != true) }
    }
    val activePractices = remember(appState.nodes) {
        appState.nodes.filter { it.p != "0" && it.isArchived != true }
    }
    val doneTodayCount = remember(activePractices, appState.ev, today) {
        activePractices.count { p -> appState.ev.any { it.n == p.id && it.d == today } }
    }
    val activeSystemsCount = remember(appState.systems) {
        appState.systems.orEmpty().count { it.status == "active" }
    }

    val sysPal = style.categoryPalette("systems")
    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        CairnCard(
            color = sysPal.soft.copy(alpha = 0.45f),
            borderColor = sysPal.border
        ) {
            CairnSectionTitle(
                title = "Domains & Practices",
                subtitle = "${pillars.size} pillars · $activeSystemsCount active systems · ${appState.dailyThreeStreak.cur}d streak",
                categoryKey = "systems",
                icon = CairnIcons.Layers,
                badgeText = "${appState.coins} coins"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnStatPill(
                    label = "Done Today",
                    value = "$doneTodayCount/${activePractices.size}",
                    categoryKey = "health",
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Pillars",
                    value = "${pillars.size}",
                    categoryKey = "systems",
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Active Systems",
                    value = "$activeSystemsCount",
                    categoryKey = "joy",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        SanctuarySectionCard(
            title = "Pillars & Skill Tree",
            categoryKey = "systems",
            icon = CairnIcons.Layers,
            actionLabel = "+ New Pillar",
            onAction = { onEditNode(null, "0") }
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    "all" to "All Pillars",
                    "outline" to "Outline",
                    "mindmap" to "Mind Map"
                ).forEach { (id, label) ->
                    val active = skillsViewMode == id
                    CairnSelectChip(
                        label = label,
                        selected = active,
                        onClick = {
                            if (id == "mindmap") onOpenMindMap()
                            else skillsViewMode = id
                        },
                        categoryKey = "systems",
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Tab
                                selected = active
                            }
                    )
                }
                CairnSelectChip(
                    label = if (showArchived) "Hide Archived" else "Archived",
                    selected = showArchived,
                    onClick = { showArchived = !showArchived },
                    categoryKey = "rest",
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            if (skillsViewMode == "outline") {
                if (pillars.isEmpty()) {
                    Text(
                        "No domains yet. Tap + New Pillar to add your first domain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                } else {
                    pillars.forEach { pillar ->
                        val children = appState.nodes.filter { it.p == pillar.id && (showArchived || it.isArchived != true) }
                        CairnSunkenBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = CairnIcons.forEmojiOrKey(pillar.e),
                                        contentDescription = null,
                                        tint = style.emberText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        pillar.n,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                }
                                Text(
                                    "${children.size} items",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.text2
                                )
                            }
                            if (children.isEmpty()) {
                                Text("No items inside this domain yet.", style = MaterialTheme.typography.labelSmall, color = style.text2)
                            } else {
                                children.forEach { kid ->
                                    val isDone = appState.ev.any { it.n == kid.id && it.d == today }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { viewModel.toggleHabit(kid.id) }
                                            .padding(start = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (isDone) CairnIcons.CheckCircle2 else CairnIcons.forEmojiOrKey(kid.e),
                                                contentDescription = null,
                                                tint = if (isDone) style.ok else style.text2,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = kid.n,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isDone) style.ok else style.text,
                                                textDecoration = if (isDone) TextDecoration.LineThrough else null
                                            )
                                        }
                                        Text(
                                            text = "Lv ${kid.masteryLevel ?: 5}/10",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                            color = style.text2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                var confirmDeleteNodeId by remember { mutableStateOf<String?>(null) }
                pillars.forEach { pillar ->
                    val children = appState.nodes.filter { it.p == pillar.id && (showArchived || it.isArchived != true) }
                    val isExpanded = pillar.id in expandedPillars.value
                    val doneCount = children.count { kid -> appState.ev.any { it.n == kid.id && it.d == today } }

                    CairnSunkenBox {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            expandedPillars.value = if (isExpanded) expandedPillars.value - pillar.id else expandedPillars.value + pillar.id
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CairnIcons.forEmojiOrKey(pillar.e),
                                contentDescription = null,
                                tint = style.emberText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(pillar.n, fontWeight = FontWeight.SemiBold, color = style.text)
                        }
                        Text(
                            "${children.size} items • $doneCount logged today",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { onEditNode(null, pillar.id) },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(CairnIcons.Plus, contentDescription = "Add Skill", tint = style.text, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { onEditNode(pillar, "0") },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(CairnIcons.Edit3, contentDescription = "Edit Pillar", tint = style.text2, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (isExpanded) {
                    if (children.isEmpty()) {
                        Text(
                            "No items inside this domain yet.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                    children.forEach { kid ->
                        val isDone = appState.ev.any { it.n == kid.id && it.d == today }
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = style.surface,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable { viewModel.toggleHabit(kid.id) }
                                    ) {
                                        Checkbox(
                                            checked = isDone,
                                            onCheckedChange = { viewModel.toggleHabit(kid.id) },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = style.primary,
                                                checkmarkColor = style.onPrimary,
                                                uncheckedColor = style.text2
                                            )
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = CairnIcons.forEmojiOrKey(kid.e),
                                                    contentDescription = null,
                                                    tint = style.emberText,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    kid.n,
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = style.text,
                                                    textDecoration = if (isDone) TextDecoration.LineThrough else null
                                                )
                                            }
                                            Text(
                                                "${kid.nature} • Lv ${kid.masteryLevel ?: 5}/10${kid.targetDeadline?.let { " • Due $it" } ?: ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = CairnMonoFamily,
                                                color = style.text2
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { onEditNode(kid, pillar.id) },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(CairnIcons.Edit3, contentDescription = "Edit", tint = style.text2, modifier = Modifier.size(18.dp))
                                        }
                                        if (confirmDeleteNodeId == kid.id) {
                                            CairnSecondaryButton(
                                                onClick = {
                                                    viewModel.deleteMindMapSubtree(kid.id)
                                                    confirmDeleteNodeId = null
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) { Text("Confirm", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                                        } else {
                                            IconButton(
                                                onClick = { confirmDeleteNodeId = kid.id },
                                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            ) {
                                                Icon(CairnIcons.Trash2, contentDescription = "Delete ${kid.n}", tint = style.danger, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                if (!kid.whyLearn.isNullOrBlank()) {
                                    Text(
                                        "Why: ${kid.whyLearn}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.emberText
                                    )
                                }
                                val linkedRoadmapCount = appState.roadmapGoals.count { it.linkedSkillId == kid.id }
                                val linkedTargetsCount = appState.measurableTargets.count { it.linkedSkillId == kid.id }
                                val linkedFieldbookGuides = FieldbookEngine.findGuidesForSkill(appState, kid.id)
                                val fieldbookEvidence = if (linkedFieldbookGuides.isNotEmpty()) {
                                    FieldbookEngine.summarizeEvidenceForSkill(appState, kid.id)
                                } else null
                                if (linkedRoadmapCount > 0 || linkedTargetsCount > 0 || linkedFieldbookGuides.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (linkedRoadmapCount > 0) {
                                            CairnSecondaryButton(
                                                onClick = { viewModel.selectGrowthHub(GrowthHub.ROADMAP) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(CairnIcons.Compass, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Roadmap ($linkedRoadmapCount)", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        if (linkedTargetsCount > 0) {
                                            CairnSecondaryButton(
                                                onClick = { viewModel.selectGrowthHub(GrowthHub.LAB) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(CairnIcons.Target, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Targets ($linkedTargetsCount)", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        if (linkedFieldbookGuides.isNotEmpty()) {
                                            CairnSecondaryButton(
                                                onClick = { viewModel.openFieldbook(linkedFieldbookGuides.first().id) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(4.dp))
                                                val evLabel = fieldbookEvidence?.let {
                                                    if (it.totalUses > 0) " (${it.totalUses}× used)" else ""
                                                } ?: ""
                                                Text("Fieldbook (${linkedFieldbookGuides.size})$evLabel", style = MaterialTheme.typography.labelSmall)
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
    }
}
}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PillarOrSkillDialog(
    initial: NodeItem?,
    defaultParentId: String,
    pillars: List<NodeItem>,
    onDismiss: () -> Unit,
    onSave: (NodeItem) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var name by remember { mutableStateOf(initial?.n ?: "") }
    var emoji by remember { mutableStateOf(initial?.e ?: "🌱") }
    var parentId by remember { mutableStateOf(initial?.p ?: defaultParentId) }
    var nature by remember { mutableStateOf(initial?.nature ?: if (parentId == "0") "habit" else "skill") }
    var whyLearn by remember { mutableStateOf(initial?.whyLearn ?: "") }
    var lifeBenefits by remember { mutableStateOf(initial?.lifeBenefits ?: "") }
    var deadline by remember { mutableStateOf(initial?.targetDeadline ?: "") }
    var anchor by remember { mutableStateOf(initial?.ifThenAnchor ?: "") }
    var mastery by remember { mutableFloatStateOf((initial?.masteryLevel ?: 5).toFloat()) }
    var nameError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) (if (parentId == "0") "New Domain Pillar" else "New Skill / Habit") else "Edit ${initial.n}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4) },
                        label = { Text("Emoji") },
                        singleLine = true,
                        modifier = Modifier.weight(0.28f)
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError != null) nameError = null
                        },
                        label = { Text("Title") },
                        isError = nameError != null,
                        singleLine = true,
                        modifier = Modifier.weight(0.72f)
                    )
                }
                nameError?.let { err ->
                    Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }
                if (parentId != "0") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("skill", "habit", "technique", "concept", "course").forEach { nt ->
                            CairnSelectChip(
                                label = nt,
                                selected = nature == nt,
                                onClick = { nature = nt },
                                isEmberHighlight = true
                            )
                        }
                    }
                    Text(
                        "Mastery Level: ${mastery.roundToInt()} / 10",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    CairnSlider(value = mastery, onValueChange = { mastery = it }, valueRange = 0f..10f, steps = 9)
                    OutlinedTextField(value = whyLearn, onValueChange = { whyLearn = it }, label = { Text("Why Learn") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = lifeBenefits, onValueChange = { lifeBenefits = it }, label = { Text("Life Benefits") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Target Deadline YYYY-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = anchor, onValueChange = { anchor = it }, label = { Text("If-Then Anchor") }, modifier = Modifier.fillMaxWidth())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            if (name.isBlank()) {
                                nameError = "Enter a title before saving."
                            } else {
                                val next = (initial ?: NodeItem(
                                    id = DateTimeUtils.nextUniqueId("node"),
                                    p = parentId,
                                    isCustom = true
                                )).copy(
                                    p = parentId,
                                    e = emoji.ifBlank { "✨" },
                                    n = name.trim(),
                                    nature = nature,
                                    masteryLevel = mastery.roundToInt(),
                                    whyLearn = whyLearn.trim().takeIf { it.isNotEmpty() },
                                    lifeBenefits = lifeBenefits.trim().takeIf { it.isNotEmpty() },
                                    targetDeadline = deadline.trim().takeIf { it.isNotEmpty() },
                                    ifThenAnchor = anchor.trim().takeIf { it.isNotEmpty() }
                                )
                                onSave(next)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                }
            }
        }
    }
}

// === HUB 2: THINGS I LEARNED (SM-2 SPACED REPETITION) ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThingsLearnedSm2HubSection(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val items = appState.learnedItems.orEmpty()
    val retention = remember(items, today) { GrowthScienceEngine.computeMemoryRetentionScience(items, today) }
    var revealMap by remember { mutableStateOf(emptySet<String>()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var confirmDeleteCardId by remember { mutableStateOf<String?>(null) }

    val learnPal = style.categoryPalette("learning")
    SanctuarySectionCard(
        title = "Things I Learned · Active Recall",
        categoryKey = "learning",
        icon = CairnIcons.Brain,
        actionLabel = "+ Add Card",
        onAction = { showAddDialog = true }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnStatPill(
                label = "Retention",
                value = "${retention.retentionIndexPct}%",
                categoryKey = "learning",
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Mastered",
                value = "${retention.retainedCount + retention.durableCount}/${retention.totalItems}",
                categoryKey = "health",
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Due Now",
                value = "${retention.dueNowCount}",
                categoryKey = if (retention.dueNowCount > 0) "joy" else "rest",
                modifier = Modifier.weight(1f)
            )
        }
        if (items.isEmpty()) {
            CairnCard(
                color = learnPal.soft.copy(alpha = 0.45f),
                borderColor = learnPal.border
            ) {
                CairnSectionTitle(
                    title = "Spaced Repetition Vault",
                    subtitle = "Tap + Add Card to save a lesson and schedule spaced active-recall prompts.",
                    categoryKey = "learning",
                    icon = CairnIcons.Sparkles
                )
            }
        }
        items.forEach { card ->
            val isDue = SpacedRepetitionEngine.isLearnedItemDue(card, today)
            val meta = SpacedRepetitionEngine.getMasteryMetadata(card.masteryLevel)
            val revealed = card.id in revealMap
            CairnSunkenBox(
                borderColor = if (isDue) learnPal.main else style.line
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryIconTile(
                            category = if (isDue) "learning" else "systems",
                            size = CategoryTileSize.SM
                        ) { tint ->
                            Icon(
                                imageVector = CairnIcons.forEmojiOrKey(card.emoji ?: meta.icon),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            card.title,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    CairnTagBadge(
                        text = if (isDue) "DUE NOW" else "Next: ${card.nextReviewDate}",
                        tint = if (isDue) learnPal.ink else style.text2,
                        background = if (isDue) learnPal.soft else style.surface,
                        border = if (isDue) learnPal.border else style.line
                    )
                }
                if (!card.recallPrompt.isNullOrBlank()) {
                    Text(
                        "Q: ${card.recallPrompt}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }
                if (revealed || card.recallPrompt.isNullOrBlank()) {
                    Text(card.takeaway, style = MaterialTheme.typography.bodySmall, color = style.text)
                    if (!card.recallAnswer.isNullOrBlank()) {
                        Text("Answer: ${card.recallAnswer}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                    }
                } else {
                    CairnSecondaryButton(onClick = { revealMap = revealMap + card.id }) {
                        Text("Reveal Answer")
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Again (0)", 3 to "Hard (3)", 4 to "Good (4)", 5 to "Easy (5)").forEach { (grade, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = false,
                            onClick = { viewModel.reviewLearnedItem(card.id, grade) },
                            isEmberHighlight = true
                        )
                    }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.openJournalWithLink(
                                JournalEntityLink("lesson", card.id, card.title),
                                JournalEntryType.STUDY_NOTE.id
                            )
                            onNavigate(SanctuaryRoute.REFLECT)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Reflect", style = MaterialTheme.typography.labelSmall)
                    }
                    val cardFieldbookGuide = appState.fieldbookGuides.orEmpty().firstOrNull { !it.archived && card.id in it.linkedLearnedItemIds }
                    if (cardFieldbookGuide != null) {
                        CairnSecondaryButton(
                            onClick = { viewModel.openFieldbook(cardFieldbookGuide.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Guide: ${cardFieldbookGuide.title.take(18)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (confirmDeleteCardId == card.id) {
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.deleteLearnedItem(card.id)
                                confirmDeleteCardId = null
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text("Confirm Delete", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                    } else {
                        IconButton(
                            onClick = { confirmDeleteCardId = card.id },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(CairnIcons.Trash2, contentDescription = "Delete ${card.title}", tint = style.danger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddLearnedCardDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, takeaway, prompt, answer ->
                viewModel.addLearnedItem(title, takeaway, "learn", "Knowledge", prompt, answer)
            }
        )
    }
}

@Composable
private fun AddLearnedCardDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, takeaway: String, prompt: String, answer: String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var title by remember { mutableStateOf("") }
    var takeaway by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "New SM-2 Knowledge Card",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (formError != null) formError = null
                    },
                    label = { Text("Concept / Title") },
                    isError = formError != null && title.isBlank(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = takeaway,
                    onValueChange = {
                        takeaway = it
                        if (formError != null) formError = null
                    },
                    label = { Text("Core Takeaway") },
                    isError = formError != null && takeaway.isBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Recall Question (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = answer, onValueChange = { answer = it }, label = { Text("Recall Answer (optional)") }, modifier = Modifier.fillMaxWidth())
                formError?.let { err ->
                    Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            if (title.isBlank() || takeaway.isBlank()) {
                                formError = "Enter both a concept title and core takeaway."
                            } else {
                                onSave(title.trim(), takeaway.trim(), prompt.trim(), answer.trim())
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Card") }
                }
            }
        }
    }
}

// === HUB 6: TRANSFORMATION STUDIO (INTENTIONAL LIFE ARCHITECT · 14 DOMAINS + CYCLES) ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransformationStudioHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val today = remember { DateTimeUtils.todayStr() }
    val domains = remember(appState.connectedDomains) {
        val existing = appState.connectedDomains.orEmpty()
        if (existing.isNotEmpty()) existing
        else RelationshipEngine.CANONICAL_DOMAIN_SEEDS.map { cfg ->
            TransformationDomain(
                id = "domain_${cfg.key}",
                key = cfg.key,
                name = cfg.name,
                icon = cfg.icon,
                color = cfg.color,
                accentHex = cfg.accentHex,
                vision = cfg.vision,
                desiredOutcome = cfg.desiredOutcome,
                whyItMatters = cfg.whyItMatters
            )
        }
    }
    val cycles = appState.transformationCycles.orEmpty()
    val trScience = remember(domains, cycles, appState.connectedGoals) {
        GrowthScienceEngine.computeTransformationScience(
            domains = domains,
            cycles = cycles,
            goals = appState.connectedGoals.orEmpty()
        )
    }
    val portfolioInsight = remember(domains, cycles, appState.connectedGoals) {
        GrowthScienceEngine.computeTransformationPortfolioInsight(
            domains = domains,
            cycles = cycles,
            goals = appState.connectedGoals.orEmpty()
        )
    }

    val activeCycles = remember(cycles) { cycles.filter { it.status == "active" } }
    val completedCyclesCount = remember(cycles) { cycles.count { it.status == "completed" } }
    val activeCycleDomainIds = remember(activeCycles, domains) {
        val rawIds = activeCycles.flatMap { it.domainIds }.map { RelationshipEngine.normalizeDomainKey(it) }.toSet()
        domains.filter { d ->
            RelationshipEngine.normalizeDomainKey(d.id) in rawIds || d.key in rawIds
        }.map { it.id }.toSet() + activeCycles.flatMap { it.domainIds }.toSet()
    }

    var portfolioFilter by rememberSaveable { mutableStateOf("all") } // all | cycle | unmeasured | gap
    var editingDomain by remember { mutableStateOf<TransformationDomain?>(null) }
    var showCycleDialog by remember { mutableStateOf(false) }
    var completingCycle by remember { mutableStateOf<TransformationCycle?>(null) }

    val radarCurrentPath = remember { Path() }
    val radarTargetPath = remember { Path() }

    val filteredDomains = remember(domains, portfolioFilter, activeCycleDomainIds) {
        when (portfolioFilter) {
            "cycle" -> domains.filter { it.id in activeCycleDomainIds || it.key in activeCycleDomainIds }
            "unmeasured" -> domains.filter { it.baseline.status != "measured" }
            "gap" -> domains.sortedByDescending { (it.baseline.targetScore - it.baseline.currentScore).coerceAtLeast(0) }
            else -> domains
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        BecomingStudioSection(
            appState = appState,
            viewModel = viewModel,
            onNavigate = onNavigate
        )

        val deepPal = style.categoryPalette("deep-work")
        SanctuarySectionCard(
            title = "Transformation Studio & 16 Whole-Life Domains",
            categoryKey = "deep-work",
            icon = CairnIcons.Compass,
            actionLabel = "+ Start Cycle",
            onAction = { showCycleDialog = true }
        ) {
        // 1. Active Cycle Command Card
        if (activeCycles.isEmpty()) {
            CairnCard(
                color = deepPal.soft.copy(alpha = 0.45f),
                borderColor = deepPal.border
            ) {
                CairnSectionTitle(
                    title = "No Active Focus Cycle",
                    subtitle = "Pick 1–4 domains for a 7, 30, 60, or 90-day sprint linked to your daily schedule.",
                    categoryKey = "deep-work",
                    icon = CairnIcons.Compass
                )
                if (completedCyclesCount > 0) {
                    Text(
                        text = "$completedCyclesCount past cycle${if (completedCyclesCount == 1) "" else "s"} completed",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.ok
                    )
                }
                CairnPrimaryButton(
                    onClick = { showCycleDialog = true },
                    containerColor = deepPal.main,
                    contentColor = style.onEmber,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start Focus Cycle", style = MaterialTheme.typography.labelMedium)
                }
            }
        } else {
            activeCycles.forEach { cyc ->
                val elapsedDays = DateTimeUtils.daysBetween(cyc.startDate, today).coerceAtLeast(0)
                val totalDays = (cyc.customDays ?: 30).coerceAtLeast(1)
                val clampedElapsed = elapsedDays.coerceAtMost(totalDays)
                val cyclePct = ((clampedElapsed.toDouble() / totalDays.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
                val cycleDomains = domains.filter { it.id in cyc.domainIds || it.key in cyc.domainIds }

                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = deepPal.soft,
                    border = BorderStroke(1.dp, deepPal.border),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnSectionTitle(
                            title = "${totalDays}-Day Focus Cycle",
                            subtitle = "Day $clampedElapsed of $totalDays",
                            categoryKey = "deep-work",
                            icon = CairnIcons.Flame,
                            badgeText = "$cyclePct%"
                        )

                        CairnProgressTrack(
                            progress = (cyclePct / 100f).coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth(),
                            indicatorColor = deepPal.main,
                            trackColor = style.surface
                        )

                        Text(
                            text = "${cyc.startDate} -> ${cyc.endDate} · ${cycleDomains.size} focus domain${if (cycleDomains.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2
                        )

                        if (cycleDomains.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                cycleDomains.forEach { dom ->
                                    CairnTagBadge(text = dom.name, isEmber = true)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CairnSecondaryButton(
                                onClick = { viewModel.generateTransformationCycleBundle(cyc.id) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bundle to Schedule", style = MaterialTheme.typography.labelSmall)
                            }
                            CairnPrimaryButton(
                                onClick = { completingCycle = cyc },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Complete & Reflect", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // 2. Whole-Life Balance, 14-Axis Radar & Bottleneck Insight
        CairnSunkenBox(borderColor = style.lineStrong) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Whole-life balance & leverage",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                CairnTagBadge(text = "Stage: ${trScience.stageOfChange}", isEmber = false)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 14-Axis Current vs 90-Day Target Radar Canvas
                val ringCol = style.line
                val targetCol = style.primary.copy(alpha = 0.42f)
                val currentCol = style.ember
                Canvas(
                    modifier = Modifier
                        .size(148.dp)
                        .semantics {
                            contentDescription = "14 domain life radar averaging ${portfolioInsight.avgCurrentScore} out of 10"
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val rMax = (size.minDimension / 2f) - 10.dp.toPx()
                    val axisCount = max(3, domains.size)

                    listOf(0.33f, 0.66f, 1.0f).forEach { frac ->
                        drawCircle(
                            color = ringCol,
                            radius = rMax * frac,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    radarCurrentPath.reset()
                    radarTargetPath.reset()

                    domains.forEachIndexed { idx, dom ->
                        val angle = -PI / 2.0 + (2.0 * PI * idx / axisCount)
                        val cosA = cos(angle).toFloat()
                        val sinA = sin(angle).toFloat()

                        drawLine(
                            color = ringCol.copy(alpha = 0.65f),
                            start = Offset(cx, cy),
                            end = Offset(cx + cosA * rMax, cy + sinA * rMax),
                            strokeWidth = 0.8.dp.toPx()
                        )

                        val currFrac = (dom.baseline.currentScore.coerceIn(0, 10) / 10f).coerceAtLeast(0.08f)
                        val tgtFrac = (dom.baseline.targetScore.coerceIn(0, 10) / 10f).coerceAtLeast(0.12f)
                        val cxPt = cx + cosA * rMax * currFrac
                        val cyPt = cy + sinA * rMax * currFrac
                        val txPt = cx + cosA * rMax * tgtFrac
                        val tyPt = cy + sinA * rMax * tgtFrac

                        if (idx == 0) {
                            radarCurrentPath.moveTo(cxPt, cyPt)
                            radarTargetPath.moveTo(txPt, tyPt)
                        } else {
                            radarCurrentPath.lineTo(cxPt, cyPt)
                            radarTargetPath.lineTo(txPt, tyPt)
                        }
                        drawCircle(
                            color = currentCol,
                            radius = 2.6.dp.toPx(),
                            center = Offset(cxPt, cyPt)
                        )
                    }
                    radarCurrentPath.close()
                    radarTargetPath.close()

                    drawPath(
                        path = radarTargetPath,
                        color = targetCol,
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = radarCurrentPath,
                        color = currentCol.copy(alpha = 0.18f)
                    )
                    drawPath(
                        path = radarCurrentPath,
                        color = currentCol,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${portfolioInsight.avgCurrentScore} -> ${portfolioInsight.avgTargetScore}/10 avg",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "Assessed ${trScience.measuredDomains}/${trScience.totalDomains} domains (${trScience.measuredPct}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    TransformationPillarBar("Energy", trScience.sdtNeeds.autonomyVitalityPct, style.ok)
                    TransformationPillarBar("Confidence", trScience.sdtNeeds.competencePct, style.ember)
                    TransformationPillarBar("Connection", trScience.sdtNeeds.relatednessPct, style.primary)
                }
            }

            // Bottleneck & Leverage Guidance
            Surface(
                shape = RoundedCornerShape(style.smallCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Next leverage · ${portfolioInsight.bottleneckArea}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.emberText
                        )
                        Text(
                            text = portfolioInsight.bottleneckHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        if (portfolioInsight.largestGapDomainName != null && portfolioInsight.largestGapPoints > 0) {
                            Text(
                                text = "Largest score gap: ${portfolioInsight.largestGapDomainName} (+${portfolioInsight.largestGapPoints} pts)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text
                            )
                        }
                    }
                    val focusDom = domains.firstOrNull { it.id == portfolioInsight.largestGapDomainId }
                    if (focusDom != null) {
                        CairnSecondaryButton(
                            onClick = { editingDomain = focusDom },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Assess", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Cross-Hub Links
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CairnSecondaryButton(
                onClick = { viewModel.selectGrowthHub(GrowthHub.ROADMAP) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(CairnIcons.Compass, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Open Roadmap (${appState.roadmapGoals.size})", style = MaterialTheme.typography.labelSmall)
            }
            CairnSecondaryButton(
                onClick = { viewModel.selectGrowthHub(GrowthHub.LAB) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(CairnIcons.Target, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Progression Targets (${appState.measurableTargets.size})", style = MaterialTheme.typography.labelSmall)
            }
        }

        // 3. Portfolio Filters
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "all" to "All ${domains.size}",
                "cycle" to "Cycle Focus (${activeCycleDomainIds.size})",
                "unmeasured" to "Unmeasured (${domains.count { it.baseline.status != "measured" }})",
                "gap" to "Largest Gap"
            ).forEach { (key, label) ->
                val isSelected = portfolioFilter == key
                CairnSelectChip(
                    label = label,
                    selected = isSelected,
                    onClick = { portfolioFilter = key },
                    isEmberHighlight = key == "cycle",
                    modifier = Modifier.semantics {
                        role = Role.Tab
                        selected = isSelected
                    }
                )
            }
        }

        if (filteredDomains.isEmpty()) {
            CairnSunkenBox {
                Text(
                    text = if (portfolioFilter == "cycle") {
                        "No active focus cycle yet — tap '+ Start Cycle' to spotlight 1–4 domains."
                    } else {
                        "All 14 domains have been assessed. Great clarity across your portfolio."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }

        // 4. 14-Domain Actionable Portfolio Cards
        filteredDomains.forEach { domain ->
            val measured = domain.baseline.status == "measured"
            val inActiveCycle = domain.id in activeCycleDomainIds || domain.key in activeCycleDomainIds
            val currScore = domain.baseline.currentScore.coerceIn(0, 10)
            val tgtScore = domain.baseline.targetScore.coerceIn(0, 10)
            val scoreGap = (tgtScore - currScore).coerceAtLeast(0)
            val domainGoalsCount = appState.roadmapGoals.count { it.domainId == domain.id || it.domainId == domain.key }
            val domainTargetsCount = appState.measurableTargets.count {
                it.category.equals(domain.key, true) || it.category.equals(domain.name, true)
            }

            CairnSunkenBox(
                borderColor = if (inActiveCycle) style.ember.copy(alpha = 0.45f) else style.line,
                modifier = Modifier.heightIn(min = 48.dp).clickable { editingDomain = domain }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = CairnIcons.forEmojiOrKey(domain.icon),
                                    contentDescription = null,
                                    tint = style.emberText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(domain.name, fontWeight = FontWeight.SemiBold, color = style.text)
                            }
                            if (inActiveCycle) {
                                CairnTagBadge(text = "In Cycle", isEmber = true)
                            }
                            CairnTagBadge(
                                text = if (measured) "Measured" else "Baseline",
                                tint = if (measured) style.ok else style.text2,
                                background = if (measured) style.okSoft else style.surface,
                                border = if (measured) style.ok.copy(alpha = 0.35f) else style.line
                            )
                        }
                        Text(
                            text = domain.vision,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (domain.desiredOutcome.isNotBlank()) {
                            Text(
                                text = "Outcome: ${domain.desiredOutcome}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$currScore->$tgtScore/10",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = style.emberText
                        )
                        if (scoreGap > 0) {
                            Text(
                                text = "+$scoreGap gap",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text2
                            )
                        }
                    }
                }

                // Current vs Target Visual Gap Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(style.surface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((tgtScore / 10f).coerceIn(0f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(style.primary.copy(alpha = 0.22f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((currScore / 10f).coerceIn(0f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (inActiveCycle || measured) style.ember else style.primary)
                    )
                }

                val obstacleSummary = domain.baseline.woopObstacle?.takeIf { it.isNotBlank() }
                val cueSummary = domain.baseline.ifThenCue?.takeIf { it.isNotBlank() }
                if (obstacleSummary != null || cueSummary != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (obstacleSummary != null) {
                            Text(
                                text = "Obstacle: $obstacleSummary",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (cueSummary != null) {
                            Text(
                                text = "If-Then: $cueSummary",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.emberText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (domainGoalsCount > 0 || domainTargetsCount > 0) {
                    Text(
                        text = "$domainGoalsCount roadmap goal${if (domainGoalsCount == 1) "" else "s"} · $domainTargetsCount target${if (domainTargetsCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.emberText
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnPrimaryButton(
                        onClick = { editingDomain = domain },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Scorecard", style = MaterialTheme.typography.labelSmall) }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.quickCreateTimeBlock(
                                QuickCreateBlockInput(
                                    title = "${domain.name}: Deliberate Practice",
                                    date = today,
                                    durationMinutes = 30,
                                    placement = QuickPlacement.NEXT_FREE,
                                    category = "learning",
                                    notes = domain.baseline.ifThenCue ?: domain.desiredOutcome,
                                    linkedEntityType = "domain",
                                    linkedEntityId = domain.id
                                )
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(CairnIcons.Clock, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Schedule 30m", style = MaterialTheme.typography.labelSmall)
                    }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.openJournalWithLink(
                                JournalEntityLink("domain", domain.id, domain.name),
                                JournalEntryType.DAILY_REFLECTION.id
                            )
                            onNavigate(SanctuaryRoute.REFLECT)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Journal", style = MaterialTheme.typography.labelSmall) }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.addLearnedItem(
                                title = "Domain Principle: ${domain.name}",
                                takeaway = "${domain.desiredOutcome} — ${domain.whyItMatters.ifBlank { domain.vision }}",
                                pillarId = "learn",
                                category = "Transformation",
                                prompt = "Why does ${domain.name} compound over this quarter?",
                                answer = domain.whyItMatters.ifBlank { domain.vision }
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Extract Lesson", style = MaterialTheme.typography.labelSmall) }
                    CairnSecondaryButton(
                        onClick = { viewModel.selectGrowthHub(GrowthHub.LAB) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Track Target", style = MaterialTheme.typography.labelSmall) }
                    val matchingBecoming = remember(appState.becomingPathways, domain.key, domain.name) {
                        appState.becomingPathways.orEmpty().firstOrNull { p ->
                            p.domainKey.equals(domain.key, ignoreCase = true) ||
                                p.domainName.equals(domain.name, ignoreCase = true)
                        }
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.convertTransformationDomainToBecoming(domain) },
                        isActive = matchingBecoming != null,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            if (matchingBecoming != null) "Open Becoming" else "→ Becoming",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
        }

        WholeLifeDomainsSection(
            appState = appState,
            viewModel = viewModel,
            onNavigate = onNavigate
        )
    }

    completingCycle?.let { cyc ->
        var reflectionNotes by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { completingCycle = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().padding(18.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Complete ${cyc.customDays ?: 30}-Day Cycle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Capture what shifted across your focus domains before claiming +50 XP and +10 coins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = reflectionNotes,
                        onValueChange = { reflectionNotes = it },
                        label = { Text("Cycle reflection notes") },
                        placeholder = { Text("What compounded? What stays in your weekly rhythm?") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { completingCycle = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.completeTransformationCycle(
                                    cyc.id,
                                    reflectionNotes.trim().ifBlank { "Completed with steady momentum" }
                                )
                                completingCycle = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Complete Cycle") }
                    }
                }
            }
        }
    }

    editingDomain?.let { d ->
        var vision by remember { mutableStateOf(d.vision) }
        var outcome by remember { mutableStateOf(d.desiredOutcome) }
        var status by remember { mutableStateOf(d.baseline.status) }
        var notes by remember { mutableStateOf(d.baseline.qualitativeNotes ?: "") }
        var currentScore by remember { mutableIntStateOf(d.baseline.currentScore.coerceIn(0, 10)) }
        var targetScore by remember { mutableIntStateOf(d.baseline.targetScore.coerceIn(0, 10)) }
        var woopObstacle by remember { mutableStateOf(d.baseline.woopObstacle ?: "") }
        var ifThenCue by remember { mutableStateOf(d.baseline.ifThenCue ?: "") }
        Dialog(onDismissRequest = { editingDomain = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().padding(18.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = CairnIcons.forEmojiOrKey(d.icon),
                            contentDescription = null,
                            tint = style.emberText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            d.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("not_measured", "measured").forEach { st ->
                            CairnSelectChip(
                                label = st.replace('_', ' '),
                                selected = status == st,
                                onClick = { status = st },
                                isEmberHighlight = true
                            )
                        }
                    }
                    Text(
                        "Current Baseline: $currentScore/10 · 90-Day Target: $targetScore/10",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.emberText
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10).forEach { sVal ->
                            CairnSelectChip(
                                label = "$sVal",
                                selected = currentScore == sVal,
                                onClick = { currentScore = sVal; status = "measured" }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(6, 7, 8, 9, 10).forEach { tVal ->
                            CairnSelectChip(
                                label = "Goal $tVal",
                                selected = targetScore == tVal,
                                onClick = { targetScore = tVal },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(value = vision, onValueChange = { vision = it }, label = { Text("Vision") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = outcome, onValueChange = { outcome = it }, label = { Text("Desired Outcome") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = woopObstacle, onValueChange = { woopObstacle = it }, label = { Text("Main Inner Obstacle") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ifThenCue, onValueChange = { ifThenCue = it }, label = { Text("If-Then Cue (When X happens -> I will Y)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Baseline Notes") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { editingDomain = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.updateTransformationDomain(
                                    d.copy(
                                        vision = vision,
                                        desiredOutcome = outcome,
                                        baseline = d.baseline.copy(
                                            status = status,
                                            qualitativeNotes = notes,
                                            currentScore = currentScore,
                                            targetScore = targetScore,
                                            woopObstacle = woopObstacle.trim().ifBlank { null },
                                            ifThenCue = ifThenCue.trim().ifBlank { null },
                                            lastAssessedDate = today
                                        ),
                                        updatedAt = System.currentTimeMillis()
                                    )
                                )
                                editingDomain = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    if (showCycleDialog) {
        var days by rememberSaveable { mutableIntStateOf(30) }
        val defaultSuggestedIds = remember(domains, portfolioInsight.largestGapDomainId) {
            val ranked = domains.sortedByDescending { (it.baseline.targetScore - it.baseline.currentScore).coerceAtLeast(0) }
            ranked.take(3).map { it.id }.toSet()
        }
        var chosenIds by remember { mutableStateOf(defaultSuggestedIds) }
        var cycleError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { showCycleDialog = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().padding(18.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Launch Transformation Cycle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        "Recommended: pre-selected top gap domains. Adjust to 1–4 domains.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7, 30, 60, 90).forEach { d ->
                            CairnSelectChip(
                                label = "${d}d",
                                selected = days == d,
                                onClick = { days = d },
                                isEmberHighlight = true
                            )
                        }
                    }
                    domains.forEach { dom ->
                        val gap = (dom.baseline.targetScore - dom.baseline.currentScore).coerceAtLeast(0)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                chosenIds = if (dom.id in chosenIds) chosenIds - dom.id else chosenIds + dom.id
                                if (cycleError != null) cycleError = null
                            }
                        ) {
                            Checkbox(
                                checked = dom.id in chosenIds,
                                onCheckedChange = {
                                    chosenIds = if (it) chosenIds + dom.id else chosenIds - dom.id
                                    if (cycleError != null) cycleError = null
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = style.primary,
                                    checkmarkColor = style.onPrimary,
                                    uncheckedColor = style.text2
                                )
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = CairnIcons.forEmojiOrKey(dom.icon),
                                        contentDescription = null,
                                        tint = style.text2,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(dom.name, style = MaterialTheme.typography.bodySmall, color = style.text)
                                }
                                Text(
                                    text = "${dom.baseline.currentScore}->${dom.baseline.targetScore} (+$gap)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.text2
                                )
                            }
                        }
                    }
                    cycleError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showCycleDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                if (chosenIds.isEmpty()) {
                                    cycleError = "Select at least one focus domain."
                                } else {
                                    viewModel.startTransformationCycle(chosenIds.toList(), days)
                                    showCycleDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Start") }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransformationPillarBar(
    label: String,
    percent: Int,
    barColor: androidx.compose.ui.graphics.Color
) {
    val style = LocalSanctuaryStyle.current
    val pct = percent.coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = style.text2)
            Text("$pct%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(style.surface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct / 100f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}

// === HUB 9: COURSES & LIBRARY STUDIO (COURSES, BOOKS, VIDEOS, STUDY QUEUE, QUOTES & NOTES) ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryBooksAndVideosHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val videoProgressMap by viewModel.videoProgressMap.collectAsState()
    val today = remember { DateTimeUtils.todayStr() }
    var filter by rememberSaveable { mutableStateOf("all") } // all | courses | books | videos | queue | quotes
    var query by rememberSaveable { mutableStateOf("") }
    var expandedCourseId by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedBookId by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedVideoId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmRemoveSamples by remember { mutableStateOf(false) }

    var logReadingBook by remember { mutableStateOf<BookResourceItem?>(null) }
    var addChapterForBook by remember { mutableStateOf<BookResourceItem?>(null) }
    var showAddBook by remember { mutableStateOf(false) }
    var showAddVideo by remember { mutableStateOf(false) }
    var showAddCourse by remember { mutableStateOf(false) }
    var logCourseSessionTarget by remember { mutableStateOf<Pair<CourseItem, String?>?>(null) }
    var addModuleForCourse by remember { mutableStateOf<CourseItem?>(null) }
    var addLessonForCourse by remember { mutableStateOf<CourseItem?>(null) }

    val courses = appState.courses.orEmpty()
    val summary = remember(courses, appState.bookResources, appState.videoResources, appState.courseSessions, appState.readingSessions, appState.learnedItems, videoProgressMap, today) {
        CourseAndLearningProgressionEngine.computeCombinedLearningSummary(
            state = appState,
            videoProgressMap = videoProgressMap,
            todayStr = today
        )
    }

    val q = query.trim().lowercase()
    val filteredCourses = remember(courses, q) {
        if (q.isEmpty()) courses
        else courses.filter { c ->
            c.title.lowercase().contains(q) ||
                c.subtitle.lowercase().contains(q) ||
                c.providerOrInstructor.lowercase().contains(q) ||
                c.category.lowercase().contains(q) ||
                c.modules.any { m ->
                    m.title.lowercase().contains(q) || m.lessons.any { l -> l.title.lowercase().contains(q) }
                }
        }
    }
    val filteredBooks = remember(appState.bookResources, q) {
        if (q.isEmpty()) appState.bookResources
        else appState.bookResources.filter {
            it.title.lowercase().contains(q) || it.author.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }
    val filteredVideos = remember(appState.videoResources, q) {
        if (q.isEmpty()) appState.videoResources
        else appState.videoResources.filter {
            it.title.lowercase().contains(q) ||
                (it.instructor ?: "").lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
    }

    val queuedCourses = remember(filteredCourses) { filteredCourses.filter { it.inStudyQueue && it.status != "completed" } }
    val queuedBooks = remember(filteredBooks) { filteredBooks.filter { it.inStudyQueue && it.status != "completed" } }
    val queuedVideos = remember(filteredVideos, videoProgressMap) {
        filteredVideos.filter { it.inStudyQueue && videoProgressMap[it.id]?.completed != true }
    }

    val totalQuotesAndNotesCount = remember(appState.bookResources, appState.videoResources, appState.courseSessions) {
        appState.bookResources.sumOf { it.favoriteQuotes.orEmpty().size } +
            appState.videoResources.count { !it.userNotes.isNullOrBlank() } +
            appState.courseSessions.orEmpty().count { !it.notes.isNullOrBlank() || !it.recallSummary.isNullOrBlank() }
    }

    val coursesCount = filteredCourses.size
    val booksCount = filteredBooks.size
    val videosCount = filteredVideos.size
    val hasSampleCourses = courses.any {
        CourseAndLearningProgressionEngine.isSeededSampleCourse(it)
    }
    val hasSampleBooks = appState.bookResources.any {
        LibraryResourceEngine.isSeededSampleBook(it)
    }
    val hasSampleVideos = appState.videoResources.any {
        LibraryResourceEngine.isSeededSampleVideo(it)
    }
    val queuedCount = summary.queuedCount
    val learningPalette = style.categoryPalette("learning")
    val joyPalette = style.categoryPalette("joy")

    CairnCard {
        CairnSectionTitle(
            title = "Courses & Library Studio",
            subtitle = "Structured courses, books, videos & recall notes",
            categoryKey = "learning",
            icon = CairnIcons.BookOpen,
            trailingActionLabel = "+ Course",
            onTrailingAction = { showAddCourse = true }
        )

        EnglishFlagshipEntryCard(
            appState = appState,
            todayStr = today,
            viewModel = viewModel,
            compactMode = false
        )

        PersonalDevelopmentEcosystemEntryCard(
            appState = appState,
            todayStr = today,
            viewModel = viewModel,
            compactMode = false
        )

        MoneyPillarEntryCard(
            appState = appState,
            todayStr = today,
            viewModel = viewModel,
            compactMode = false
        )

        val activeFbCount = appState.fieldbookGuides.orEmpty().count { !it.archived }
        val totalFbUses = appState.fieldbookGuides.orEmpty().sumOf { it.useCount }
        Surface(
            shape = RoundedCornerShape(style.controlCorner),
            color = joyPalette.soft,
            border = BorderStroke(1.dp, joyPalette.border),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconTile(category = "joy", size = CategoryTileSize.SM)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Cairn Fieldbook",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = joyPalette.ink
                        )
                        Text(
                            text = if (activeFbCount > 0) {
                                "$activeFbCount guides, recipes & playbooks · $totalFbUses uses"
                            } else {
                                "Recipes, step guides, playbooks & decision trees"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CairnPrimaryButton(
                    onClick = { viewModel.openFieldbook() },
                    containerColor = joyPalette.main,
                    contentColor = style.onEmber,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Fieldbook", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search courses, lessons, books, or videos") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        val studioTabs = remember(
            coursesCount,
            booksCount,
            videosCount,
            queuedCount,
            totalQuotesAndNotesCount
        ) {
            listOf(
                CairnDomainTabItem("all", "All", "learning", CairnIcons.LayoutGrid, coursesCount + booksCount + videosCount),
                CairnDomainTabItem("courses", "Courses", "deep-work", CairnIcons.BookOpen, coursesCount),
                CairnDomainTabItem("books", "Books", "rest", CairnIcons.BookOpen, booksCount),
                CairnDomainTabItem("videos", "Videos", "systems", CairnIcons.Play, videosCount),
                CairnDomainTabItem("queue", "Queue", "joy", CairnIcons.Clock, queuedCount),
                CairnDomainTabItem("quotes", "Notes", "relationships", CairnIcons.Sparkles, totalQuotesAndNotesCount),
                CairnDomainTabItem("clx", ".clx Packs", "learning", CairnIcons.Layers)
            )
        }
        CairnSubTabBar(
            items = studioTabs,
            selectedValue = filter,
            onSelect = { filter = it }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSecondaryButton(
                onClick = { showAddBook = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("+ Book", style = MaterialTheme.typography.labelSmall)
            }
            CairnSecondaryButton(
                onClick = { showAddVideo = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("+ Video", style = MaterialTheme.typography.labelSmall)
            }
            if (hasSampleCourses || hasSampleBooks || hasSampleVideos) {
                CairnSecondaryButton(
                    onClick = { confirmRemoveSamples = !confirmRemoveSamples },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        if (confirmRemoveSamples) "Cancel" else "Samples",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        if (confirmRemoveSamples && (hasSampleCourses || hasSampleBooks || hasSampleVideos)) {
            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.45f)) {
                Text(
                    text = "Remove built-in starter sample courses, books, or videos while keeping all your custom items.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (hasSampleCourses) {
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.removeSampleCourses()
                                confirmRemoveSamples = false
                            }
                        ) { Text("Clear Sample Courses", style = MaterialTheme.typography.labelSmall) }
                    }
                    if (hasSampleBooks) {
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.removeSampleBooks()
                                confirmRemoveSamples = false
                            }
                        ) { Text("Clear Sample Books", style = MaterialTheme.typography.labelSmall) }
                    }
                    if (hasSampleVideos) {
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.removeSampleVideos()
                                confirmRemoveSamples = false
                            }
                        ) { Text("Clear Sample Videos", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        // Combined Learning Studio Momentum Banner with Pastel Stat Pills
        Surface(
            shape = RoundedCornerShape(style.controlCorner),
            color = learningPalette.soft,
            border = BorderStroke(1.dp, learningPalette.border),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Learning Momentum",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = learningPalette.ink
                    )
                    Text(
                        text = "${summary.totalStudyHours}h total · ${summary.weeklyLearningMinutes}m/7d",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = learningPalette.ink
                    )
                }
                Text(
                    text = summary.recommendedNextAction,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = style.text
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnStatPill(
                        label = "Lessons",
                        value = "${summary.completedLessons}/${summary.totalLessons}",
                        categoryKey = "deep-work",
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Books & Videos",
                        value = "${summary.completedBooks + summary.completedVideos}/${summary.totalBooks + summary.totalVideos}",
                        categoryKey = "rest",
                        modifier = Modifier.weight(1f)
                    )
                    CairnStatPill(
                        label = "Recall Due",
                        value = "${summary.dueRecallCards}",
                        categoryKey = "joy",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Starter Course Curriculum Templates Strip (shown on All & Courses tabs)
        if (filter in setOf("all", "courses")) {
            val templates = remember {
                listOf(
                    "habit_architecture" to "Habit Architecture",
                    "communication_mastery" to "Clear Communication",
                    "physical_foundations" to "Bodyweight Strength",
                    "tech_sprint" to "Tech Mastery Sprint"
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Guided curriculum templates",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(templates, key = { it.first }) { (tplKey, tplTitle) ->
                        CairnSecondaryButton(
                            onClick = { viewModel.applyCourseTemplate(tplKey) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("+ $tplTitle", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        val displayedCourses = when (filter) {
            "all", "courses" -> filteredCourses
            "queue" -> queuedCourses
            else -> emptyList()
        }
        val displayedBooks = when (filter) {
            "all", "books" -> filteredBooks
            "queue" -> queuedBooks
            else -> emptyList()
        }
        val displayedVideos = when (filter) {
            "all", "videos" -> filteredVideos
            "queue" -> queuedVideos
            else -> emptyList()
        }

        when {
            filter == "clx" -> {
                ClxLearningSection(appState = appState, viewModel = viewModel)
            }
            filter == "all" && courses.isEmpty() && appState.bookResources.isEmpty() && appState.videoResources.isEmpty() -> {
                Text(
                    "No courses, books, or masterclass videos yet. Add a resource or starter template to begin tracking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
            filter == "courses" && courses.isEmpty() -> {
                Text(
                    "No courses yet. Tap + Course or pick a guided curriculum template above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
            filter == "books" && appState.bookResources.isEmpty() -> {
                Text(
                    "No books in your library yet. Tap + Book to add one.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
            filter == "videos" && appState.videoResources.isEmpty() -> {
                Text(
                    "No masterclass videos saved yet. Tap + Video to add one.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
            filter == "queue" && displayedCourses.isEmpty() && displayedBooks.isEmpty() && displayedVideos.isEmpty() -> {
                Text(
                    "Your Study Queue is clear. Tap Queue on any course, book, or video to line up what to tackle next.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }

        // === COURSES LIST ===
        if (displayedCourses.isNotEmpty()) {
            var confirmDeleteCourseId by remember { mutableStateOf<String?>(null) }
            Text(
                text = "COURSES (${displayedCourses.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.emberText
            )
            displayedCourses.forEach { course ->
                val snap = remember(course) { CourseAndLearningProgressionEngine.computeCourseProgress(course) }
                val isSampleCourse = CourseAndLearningProgressionEngine.isSeededSampleCourse(course)
                val isExpanded = expandedCourseId == course.id
                val courseSessionsForItem = remember(appState.courseSessions, course.id) {
                    appState.courseSessions.orEmpty().filter { it.courseId == course.id }
                }
                val isSyncedToRoadmap = !course.linkedRoadmapGoalId.isNullOrBlank() &&
                    appState.roadmapGoals.any { it.id == course.linkedRoadmapGoalId }

                CairnSunkenBox(borderColor = if (course.inStudyQueue) style.ember.copy(alpha = 0.45f) else style.line) {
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
                                    imageVector = CairnIcons.forEmojiOrKey(course.icon),
                                    contentDescription = null,
                                    tint = style.emberText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(course.title, fontWeight = FontWeight.SemiBold, color = style.text)
                            }
                            Text(
                                buildString {
                                    append(course.providerOrInstructor.ifBlank { course.category })
                                    append(" · ${snap.completedLessons}/${snap.totalLessons} lessons (${snap.progressPercent}%)")
                                    if (course.studyMinutesLogged > 0) append(" · ${course.studyMinutesLogged}m")
                                    if (course.currentStreakDays > 0) append(" · ${course.currentStreakDays}d streak")
                                    if (isSampleCourse) append(" · Starter")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                        }
                        CairnPrimaryButton(
                            onClick = { logCourseSessionTarget = course to snap.nextLesson?.id },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Log Study", fontSize = 11.sp, maxLines = 1, softWrap = false)
                        }
                    }

                    if (course.subtitle.isNotBlank()) {
                        Text(
                            text = course.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }

                    CairnProgressTrack(
                        progress = (snap.progressPercent / 100f).coerceIn(0f, 1f),
                        indicatorColor = if (snap.progressPercent == 100) style.ok else style.ember,
                        trackColor = style.lineStrong,
                        modifier = Modifier.fillMaxWidth()
                    )

                    snap.nextLesson?.let { nextLesson ->
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = style.surface,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "NEXT LESSON${snap.nextModuleTitle?.let { " · $it" } ?: ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.emberText
                                    )
                                    Text(
                                        text = "${nextLesson.title} (${nextLesson.durationMinutes}m · ~${snap.estimatedSessionsLeft} left)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = style.text
                                    )
                                }
                                CairnSecondaryButton(
                                    onClick = { viewModel.toggleCourseLesson(course.id, nextLesson.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Complete", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    var showCourseActionsMenu by remember(course.id) { mutableStateOf(false) }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(listOf("planned", "active", "paused", "completed"), key = { it }) { st ->
                            val statusCat = when (st) {
                                "active" -> "deep-work"
                                "completed" -> "health"
                                "paused" -> "rest"
                                else -> "systems"
                            }
                            CairnSelectChip(
                                label = st.replaceFirstChar { it.uppercase() },
                                selected = course.status == st,
                                onClick = { viewModel.updateCourseStatus(course.id, st) },
                                categoryKey = statusCat
                            )
                        }
                        item(key = "queue_${course.id}") {
                            CairnSelectChip(
                                label = if (course.inStudyQueue) "In Queue" else "+ Queue",
                                selected = course.inStudyQueue,
                                onClick = { viewModel.toggleCourseStudyQueue(course.id) },
                                categoryKey = "joy"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnSecondaryButton(
                            onClick = { expandedCourseId = if (isExpanded) null else course.id },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                if (isExpanded) "Hide Syllabus" else "Syllabus (${snap.completedLessons}/${snap.totalLessons})",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.scheduleLearningTimeBlock("course", course.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Schedule", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(
                            onClick = { viewModel.toggleCourseFavorite(course.id) },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                CairnIcons.Heart,
                                contentDescription = "Favorite ${course.title}",
                                tint = if (course.isFavorite) style.ember else style.text3,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showCourseActionsMenu = true },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    CairnIcons.MoreHorizontal,
                                    contentDescription = "More actions for ${course.title}",
                                    tint = style.text2,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showCourseActionsMenu,
                                onDismissRequest = { showCourseActionsMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isSyncedToRoadmap) "Open in Roadmap" else "Syllabus → Roadmap") },
                                    onClick = {
                                        showCourseActionsMenu = false
                                        if (isSyncedToRoadmap) viewModel.selectGrowthHub(GrowthHub.ROADMAP)
                                        else viewModel.convertCourseSyllabusToRoadmap(course.id)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Write Private Note") },
                                    onClick = {
                                        showCourseActionsMenu = false
                                        viewModel.openJournalWithLink(
                                            JournalEntityLink("course", course.id, course.title),
                                            JournalEntryType.STUDY_NOTE.id
                                        )
                                        onNavigate(SanctuaryRoute.REFLECT)
                                    }
                                )
                                val activeBecomingPathway = appState.becomingPathways.orEmpty().firstOrNull { it.status == "active" }
                                if (activeBecomingPathway != null) {
                                    val alreadyLinkedCourse = course.id in activeBecomingPathway.linkedCourseIds
                                    DropdownMenuItem(
                                        text = { Text(if (alreadyLinkedCourse) "Linked to Becoming ✓" else "Link → Becoming") },
                                        onClick = {
                                            showCourseActionsMenu = false
                                            viewModel.linkLearningResourceToBecoming(
                                                pathwayId = activeBecomingPathway.id,
                                                resourceType = "course",
                                                resourceId = course.id,
                                                resourceTitle = course.title,
                                                suggestedPracticeTitle = if (alreadyLinkedCourse) "" else "Apply ${course.title}"
                                            )
                                        }
                                    )
                                }
                                if (!isSampleCourse) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (confirmDeleteCourseId == course.id) "Confirm Delete Course" else "Delete Course",
                                                color = style.danger
                                            )
                                        },
                                        onClick = {
                                            if (confirmDeleteCourseId == course.id) {
                                                viewModel.deleteCustomCourse(course.id)
                                                confirmDeleteCourseId = null
                                                showCourseActionsMenu = false
                                            } else {
                                                confirmDeleteCourseId = course.id
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (isExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "MODULES & LESSONS (${course.modules.size} modules)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text2
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CairnSecondaryButton(
                                        onClick = { addModuleForCourse = course },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) { Text("+ Module", style = MaterialTheme.typography.labelSmall) }
                                    CairnSecondaryButton(
                                        onClick = { addLessonForCourse = course },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) { Text("+ Lesson", style = MaterialTheme.typography.labelSmall) }
                                }
                            }

                            if (course.modules.isEmpty()) {
                                Text(
                                    text = "No modules or lessons yet. Tap + Module or + Lesson to structure this syllabus.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            } else {
                                course.modules.sortedBy { it.order }.forEach { mod ->
                                    Surface(
                                        shape = RoundedCornerShape(style.smallCorner),
                                        color = style.surface,
                                        border = BorderStroke(1.dp, style.line),
                                        tonalElevation = 0.dp
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${mod.title} (${mod.lessons.count { it.completed }}/${mod.lessons.size})",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = style.text
                                            )
                                            if (mod.summary.isNotBlank()) {
                                                Text(
                                                    text = mod.summary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = style.text2
                                                )
                                            }
                                            mod.lessons.sortedBy { it.order }.forEach { les ->
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .clip(RoundedCornerShape(style.smallCorner))
                                                        .clickable { viewModel.toggleCourseLesson(course.id, les.id) }
                                                        .padding(vertical = 4.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Checkbox(
                                                            checked = les.completed,
                                                            onCheckedChange = { viewModel.toggleCourseLesson(course.id, les.id) },
                                                            colors = CheckboxDefaults.colors(checkedColor = style.ember)
                                                        )
                                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(
                                                                text = les.title,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.Medium,
                                                                color = if (les.completed) style.text2 else style.text,
                                                                textDecoration = if (les.completed) TextDecoration.LineThrough else null
                                                            )
                                                            Text(
                                                                text = "${les.durationMinutes}m · ${les.lessonType}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontFamily = CairnMonoFamily,
                                                                color = style.text2
                                                            )
                                                        }
                                                    }
                                                    if (les.keyConcept.isNotBlank()) {
                                                        Text(
                                                            text = "Key Idea: ${les.keyConcept}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = style.text2,
                                                            modifier = Modifier.padding(start = 42.dp)
                                                        )
                                                    }
                                                    if (les.practicalExercise.isNotBlank()) {
                                                        Text(
                                                            text = "Action: ${les.practicalExercise}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = style.emberText,
                                                            modifier = Modifier.padding(start = 42.dp)
                                                        )
                                                    }
                                                    Row(
                                                        modifier = Modifier.padding(start = 42.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        CairnSecondaryButton(
                                                            onClick = { viewModel.extractRecallCardFromCourseLesson(course.id, les.id) },
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            Text(
                                                                if (les.recallCardCreated) "Recall Saved ✓" else "Extract Recall",
                                                                style = MaterialTheme.typography.labelSmall
                                                            )
                                                        }
                                                        CairnSecondaryButton(
                                                            onClick = { logCourseSessionTarget = course to les.id },
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            Text("Study Lesson", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (courseSessionsForItem.isNotEmpty()) {
                                Text(
                                    text = "RECENT STUDY SESSIONS (${courseSessionsForItem.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text2
                                )
                                courseSessionsForItem.take(3).forEach { ses ->
                                    Text(
                                        text = "${ses.date} · ${ses.durationMinutes}m${ses.lessonTitle?.let { " · $it" } ?: ""}${ses.recallSummary?.let { " — “$it”" } ?: ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // === BOOKS LIST ===
        if (displayedBooks.isNotEmpty()) {
            var confirmDeleteBookId by remember { mutableStateOf<String?>(null) }
            Text(
                text = "BOOKS (${displayedBooks.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.emberText
            )
            displayedBooks.forEach { book ->
                val computedPct = LibraryResourceEngine.calcReadingPercent(book.pagesRead, book.totalPages, book.chapters)
                val velocityEta = remember(book, appState.readingSessions) {
                    CourseAndLearningProgressionEngine.estimateBookFinishEta(book, appState.readingSessions)
                }
                val isSample = LibraryResourceEngine.isSeededSampleBook(book)
                val isExpanded = expandedBookId == book.id
                CairnSunkenBox(borderColor = if (book.inStudyQueue) style.ember.copy(alpha = 0.45f) else style.line) {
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
                                    imageVector = CairnIcons.forEmojiOrKey(book.coverEmoji),
                                    contentDescription = null,
                                    tint = style.emberText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(book.title, fontWeight = FontWeight.SemiBold, color = style.text)
                            }
                            Text(
                                "${book.author} • ${book.pagesRead}/${book.totalPages}p ($computedPct%) • ${velocityEta.paceLabel}${if (isSample) " · Sample" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                        }
                        CairnPrimaryButton(
                            onClick = { logReadingBook = book },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Log Pages", fontSize = 11.sp, maxLines = 1, softWrap = false)
                        }
                    }
                    CairnProgressTrack(
                        progress = (computedPct / 100f).coerceIn(0f, 1f),
                        indicatorColor = if (computedPct == 100) style.ok else style.ember,
                        trackColor = style.lineStrong,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("want_to_read", "reading", "completed").forEach { st ->
                            CairnSelectChip(
                                label = st.replace('_', ' '),
                                selected = book.status == st,
                                onClick = { viewModel.updateBookStatusAndRating(book.id, st, null) },
                                isEmberHighlight = true
                            )
                        }
                        CairnSelectChip(
                            label = if (book.inStudyQueue) "In Queue" else "+ Queue",
                            selected = book.inStudyQueue,
                            onClick = { viewModel.toggleBookStudyQueue(book.id) },
                            isEmberHighlight = true
                        )
                        CairnSecondaryButton(
                            onClick = { expandedBookId = if (isExpanded) null else book.id },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                when {
                                    isExpanded -> "Hide Details"
                                    book.chapters.isEmpty() -> "Chapters & Quotes"
                                    else -> "Chapters (${book.chapters.count { it.read }}/${book.chapters.size})"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.scheduleLearningTimeBlock("book", book.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Schedule Block", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.addLearnedItem(
                                    title = book.title,
                                    takeaway = "Key synthesis from ${book.author} (${book.pagesRead}/${book.totalPages}p)",
                                    pillarId = "learn",
                                    category = "Book Study",
                                    prompt = "What core mental model from '${book.title}' can I apply today?",
                                    answer = book.keyConcepts.firstOrNull()
                                        ?: book.chapters.flatMap { it.keyTakeaways }.firstOrNull()
                                        ?: book.userNotes.takeIf { it.isNotBlank() }
                                        ?: "Apply one deliberate behavior from this reading today."
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Extract Lesson", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.openJournalWithLink(
                                    JournalEntityLink("book", book.id, book.title),
                                    JournalEntryType.STUDY_NOTE.id
                                )
                                onNavigate(SanctuaryRoute.REFLECT)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Write Private Note", style = MaterialTheme.typography.labelSmall)
                        }
                        val activeBecomingForBook = appState.becomingPathways.orEmpty().firstOrNull { it.status == "active" }
                        if (activeBecomingForBook != null) {
                            val alreadyLinkedBook = book.id in activeBecomingForBook.linkedBookIds
                            CairnSecondaryButton(
                                onClick = {
                                    viewModel.linkLearningResourceToBecoming(
                                        pathwayId = activeBecomingForBook.id,
                                        resourceType = "book",
                                        resourceId = book.id,
                                        resourceTitle = book.title,
                                        suggestedPracticeTitle = if (alreadyLinkedBook) "" else "Practice from ${book.title}"
                                    )
                                },
                                isActive = alreadyLinkedBook,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    if (alreadyLinkedBook) "Linked to Becoming ✓" else "→ Becoming",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        if (!isSample) {
                            if (confirmDeleteBookId == book.id) {
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.deleteCustomBook(book.id)
                                        confirmDeleteBookId = null
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Confirm Delete", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                            } else {
                                IconButton(
                                    onClick = { confirmDeleteBookId = book.id },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(CairnIcons.Trash2, contentDescription = "Delete ${book.title}", tint = style.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (isExpanded) {
                        val quotes = book.favoriteQuotes.orEmpty()
                        var draftQuote by remember(book.id) { mutableStateOf("") }
                        var quoteError by remember(book.id) { mutableStateOf<String?>(null) }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Velocity ETA: ${velocityEta.paceLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.emberText
                            )
                            Text(
                                text = "FAVORITE QUOTES (${quotes.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text2
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = draftQuote,
                                    onValueChange = {
                                        draftQuote = it
                                        if (quoteError != null) quoteError = null
                                    },
                                    label = { Text("Add favorite quote or passage") },
                                    isError = quoteError != null,
                                    modifier = Modifier.weight(1f)
                                )
                                CairnSecondaryButton(
                                    onClick = {
                                        val qCheck = LibraryResourceEngine.validateQuoteInput(draftQuote)
                                        if (!qCheck.ok) {
                                            quoteError = qCheck.error
                                        } else {
                                            viewModel.addBookQuote(book.id, draftQuote)
                                            draftQuote = ""
                                            quoteError = null
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                ) { Text("+ Quote", style = MaterialTheme.typography.labelSmall) }
                            }
                            quoteError?.let { err ->
                                Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                            }

                            quotes.forEachIndexed { qIdx, quoteText ->
                                Surface(
                                    shape = RoundedCornerShape(style.smallCorner),
                                    color = style.surface,
                                    border = BorderStroke(1.dp, style.line),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "“$quoteText”",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            CairnSecondaryButton(
                                                onClick = {
                                                    viewModel.addLearnedItem(
                                                        title = "Quote: ${book.title}",
                                                        takeaway = quoteText,
                                                        pillarId = "learn",
                                                        category = "Book Quote",
                                                        prompt = "Which insight from '${book.title}' does this quote reinforce?",
                                                        answer = quoteText
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                            ) { Text("Save Card", style = MaterialTheme.typography.labelSmall) }
                                            IconButton(
                                                onClick = { viewModel.removeBookQuote(book.id, qIdx) },
                                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            ) {
                                                Icon(
                                                    CairnIcons.Trash2,
                                                    contentDescription = "Delete quote",
                                                    tint = style.text3,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CHAPTERS (${book.chapters.count { it.read }}/${book.chapters.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text2
                                )
                                CairnSecondaryButton(
                                    onClick = { addChapterForBook = book },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("+ Add Chapter", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (book.chapters.isEmpty()) {
                                Text(
                                    text = "No chapters added yet. Tap + Add Chapter to break this book into trackable chapters and notes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            } else {
                                book.chapters.forEach { ch ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(style.smallCorner))
                                            .clickable { viewModel.toggleBookChapter(book.id, ch.id) }
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Checkbox(
                                            checked = ch.read,
                                            onCheckedChange = { viewModel.toggleBookChapter(book.id, ch.id) },
                                            colors = CheckboxDefaults.colors(checkedColor = style.ember)
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = ch.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = if (ch.read) style.text2 else style.text,
                                                textDecoration = if (ch.read) TextDecoration.LineThrough else null
                                            )
                                            if (ch.summary.isNotBlank()) {
                                                Text(
                                                    text = ch.summary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = style.text2
                                                )
                                            }
                                            if (ch.practicalExercise.isNotBlank()) {
                                                Text(
                                                    text = "Practice: ${ch.practicalExercise}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = style.emberText
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { viewModel.removeBookChapter(book.id, ch.id) },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                CairnIcons.Trash2,
                                                contentDescription = "Remove chapter ${ch.title}",
                                                tint = style.text3,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // === VIDEOS LIST ===
        if (displayedVideos.isNotEmpty()) {
            var confirmDeleteVideoId by remember { mutableStateOf<String?>(null) }
            Text(
                text = "MASTERCLASS VIDEOS (${displayedVideos.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.emberText
            )
            displayedVideos.forEach { vid ->
                val vProgress = videoProgressMap[vid.id]
                val watchPct = LibraryResourceEngine.computeVideoProgressPercent(vid, vProgress)
                val isCompleted = vProgress?.completed == true
                val isSampleVideo = LibraryResourceEngine.isSeededSampleVideo(vid)
                val urlValid = LibraryResourceEngine.validateHttpUrl(vid.url, allowEmpty = false).ok
                val isNotesOpen = expandedVideoId == vid.id
                CairnSunkenBox(borderColor = if (vid.inStudyQueue) style.ember.copy(alpha = 0.45f) else style.line) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = CairnIcons.forEmojiOrKey(vid.thumbnailEmoji),
                                    contentDescription = null,
                                    tint = style.emberText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(vid.title, fontWeight = FontWeight.SemiBold, color = style.text)
                            }
                            Text(
                                "${vid.instructor ?: vid.category} • ${vid.durationLabel} • ${if (isCompleted) "Completed" else "$watchPct% watched"}${if (isSampleVideo) " · Sample" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleVideoFavorite(vid.id) },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                CairnIcons.Heart,
                                contentDescription = "Favorite ${vid.title}",
                                tint = if (vid.isFavorite) style.ember else style.text3,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (vid.url.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    if (!urlValid) {
                                        viewModel.showToast("Unsafe or invalid external video URL.")
                                    } else {
                                        val opened = com.selfcarehero.nativeapp.domain.SafeExternalLinkPolicy.openSafeHttpUrl(context, vid.url)
                                        if (opened) {
                                            viewModel.updateVideoPlaybackProgress(
                                                vid.id,
                                                max(vProgress?.watchedSeconds ?: 0, 60),
                                                LibraryResourceEngine.parseDurationLabelToSeconds(vid.durationLabel)
                                            )
                                        } else {
                                            viewModel.showToast("Could not open video link on this device.")
                                        }
                                    }
                                },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.ArrowRight, contentDescription = "Open ${vid.title}", tint = style.text, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    CairnProgressTrack(
                        progress = (watchPct / 100f).coerceIn(0f, 1f),
                        indicatorColor = if (isCompleted) style.ok else style.ember,
                        trackColor = style.lineStrong,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(
                            label = if (vid.inStudyQueue) "In Queue" else "+ Queue",
                            selected = vid.inStudyQueue,
                            onClick = { viewModel.toggleVideoStudyQueue(vid.id) },
                            isEmberHighlight = true
                        )
                        CairnSecondaryButton(
                            onClick = { viewModel.toggleVideoCompleted(vid.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(if (isCompleted) "Completed" else "Mark Complete", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.scheduleLearningTimeBlock("video", vid.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Schedule Block", style = MaterialTheme.typography.labelSmall)
                        }
                        if (watchPct > 0 || isCompleted) {
                            CairnSecondaryButton(
                                onClick = { viewModel.resetVideoProgress(vid.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Reset Progress", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.addLearnedItem(
                                    title = vid.title,
                                    takeaway = "${vid.category} masterclass (${vid.durationLabel}) by ${vid.instructor ?: "Instructor"}",
                                    pillarId = "learn",
                                    category = "Video Study",
                                    prompt = "What central insight from '${vid.title}' should I recall?",
                                    answer = vid.userNotes?.takeIf { it.isNotBlank() }
                                        ?: vid.description.takeIf { it.isNotBlank() }
                                        ?: "Practice the core lesson from this session today."
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Extract Lesson", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = { expandedVideoId = if (isNotesOpen) null else vid.id },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(if (isNotesOpen) "Hide Notes" else if (!vid.userNotes.isNullOrBlank()) "Study Notes (Saved)" else "Study Notes", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.openJournalWithLink(
                                    JournalEntityLink("video", vid.id, vid.title),
                                    JournalEntryType.STUDY_NOTE.id
                                )
                                onNavigate(SanctuaryRoute.REFLECT)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Write Private Note", style = MaterialTheme.typography.labelSmall)
                        }
                        if (!isSampleVideo) {
                            if (confirmDeleteVideoId == vid.id) {
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.deleteCustomVideo(vid.id)
                                        confirmDeleteVideoId = null
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Confirm Delete", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                            } else {
                                IconButton(
                                    onClick = { confirmDeleteVideoId = vid.id },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(CairnIcons.Trash2, contentDescription = "Delete ${vid.title}", tint = style.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (isNotesOpen) {
                        var draftNotes by remember(vid.id, vid.userNotes) { mutableStateOf(vid.userNotes.orEmpty()) }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = draftNotes,
                                onValueChange = { draftNotes = it },
                                label = { Text("Lecture Study Notes") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CairnPrimaryButton(
                                    onClick = { viewModel.saveVideoStudyNote(vid.id, draftNotes) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) { Text("Save Notes", style = MaterialTheme.typography.labelSmall) }
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.saveVideoStudyNote(vid.id, draftNotes)
                                        viewModel.openJournalWithLink(
                                            JournalEntityLink("video", vid.id, vid.title),
                                            JournalEntryType.STUDY_NOTE.id
                                        )
                                        onNavigate(SanctuaryRoute.REFLECT)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) { Text("Reflect in Journal", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        }

        // === QUOTES & STUDY NOTES AGGREGATED VIEW ===
        if (filter == "quotes") {
            val bookQuotes = remember(filteredBooks) {
                filteredBooks.flatMap { bk ->
                    bk.favoriteQuotes.orEmpty().mapIndexed { idx, txt -> Triple(bk, idx, txt) }
                }
            }
            val courseNoteSessions = remember(appState.courseSessions, q) {
                appState.courseSessions.orEmpty().filter { ses ->
                    (!ses.notes.isNullOrBlank() || !ses.recallSummary.isNullOrBlank()) &&
                        (q.isEmpty() || ses.courseTitle.lowercase().contains(q) ||
                            (ses.notes ?: "").lowercase().contains(q) ||
                            (ses.recallSummary ?: "").lowercase().contains(q))
                }
            }
            val videoNoteItems = remember(filteredVideos) {
                filteredVideos.filter { !it.userNotes.isNullOrBlank() }
            }

            if (bookQuotes.isEmpty() && courseNoteSessions.isEmpty() && videoNoteItems.isEmpty()) {
                Text(
                    "No quotes or study notes saved yet. Add a favorite quote on any book or write a takeaway during a course or video session.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                if (bookQuotes.isNotEmpty()) {
                    Text(
                        text = "SAVED BOOK QUOTES (${bookQuotes.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                    bookQuotes.forEach { (bk, qIdx, quoteTxt) ->
                        CairnSunkenBox {
                            Text("“$quoteTxt”", style = MaterialTheme.typography.bodySmall, color = style.text)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${bk.title} · ${bk.author}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.addLearnedItem(
                                                title = "Quote: ${bk.title}",
                                                takeaway = quoteTxt,
                                                pillarId = "learn",
                                                category = "Book Quote",
                                                prompt = "Which insight from '${bk.title}' does this quote reinforce?",
                                                answer = quoteTxt
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) { Text("Save Card", style = MaterialTheme.typography.labelSmall) }
                                    IconButton(
                                        onClick = { viewModel.removeBookQuote(bk.id, qIdx) },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Trash2, contentDescription = "Remove quote", tint = style.text3, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (courseNoteSessions.isNotEmpty()) {
                    Text(
                        text = "COURSE STUDY NOTES (${courseNoteSessions.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                    courseNoteSessions.forEach { ses ->
                        val noteBody = ses.recallSummary ?: ses.notes.orEmpty()
                        CairnSunkenBox {
                            Text(
                                text = "${ses.courseTitle}${ses.lessonTitle?.let { " · $it" } ?: ""}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(noteBody, style = MaterialTheme.typography.bodySmall, color = style.text2)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${ses.date} · ${ses.durationMinutes}m${ses.confidenceRating?.let { " · Confidence $it/5" } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.addLearnedItem(
                                            title = ses.lessonTitle ?: ses.courseTitle,
                                            takeaway = noteBody,
                                            pillarId = "learn",
                                            category = "Course Study",
                                            prompt = "Explain this insight from '${ses.courseTitle}':",
                                            answer = noteBody
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) { Text("Save Card", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }

                if (videoNoteItems.isNotEmpty()) {
                    Text(
                        text = "VIDEO STUDY NOTES (${videoNoteItems.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                    videoNoteItems.forEach { vid ->
                        CairnSunkenBox {
                            Text(vid.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(vid.userNotes.orEmpty(), style = MaterialTheme.typography.bodySmall, color = style.text2)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.addLearnedItem(
                                            title = vid.title,
                                            takeaway = vid.userNotes.orEmpty(),
                                            pillarId = "learn",
                                            category = "Video Study",
                                            prompt = "What insight did you capture from '${vid.title}'?",
                                            answer = vid.userNotes.orEmpty()
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) { Text("Save Card", style = MaterialTheme.typography.labelSmall) }
                                CairnSecondaryButton(
                                    onClick = {
                                        viewModel.openJournalWithLink(
                                            JournalEntityLink("video", vid.id, vid.title),
                                            JournalEntryType.STUDY_NOTE.id
                                        )
                                        onNavigate(SanctuaryRoute.REFLECT)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) { Text("Reflect in Journal", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        }
    }

    // === MODAL: CREATE CUSTOM COURSE ===
    if (showAddCourse) {
        var title by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        var provider by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Personal Growth") }
        var difficulty by remember { mutableStateOf("foundations") }
        var hoursStr by remember { mutableStateOf("3.0") }
        var externalUrl by remember { mutableStateOf("") }
        var firstModule by remember { mutableStateOf("") }
        var firstLesson by remember { mutableStateOf("") }
        var addToQueue by remember { mutableStateOf(true) }
        var titleError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showAddCourse = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Create Course Track",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Course Title") },
                        isError = titleError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    titleError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("Outcome or Subtitle (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = provider,
                            onValueChange = { provider = it },
                            label = { Text("Instructor / Source") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = hoursStr,
                            onValueChange = { hoursStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Est. Hours") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("foundations", "intermediate", "advanced").forEach { lvl ->
                            CairnSelectChip(
                                label = lvl.replaceFirstChar { it.uppercase() },
                                selected = difficulty == lvl,
                                onClick = { difficulty = lvl },
                                isEmberHighlight = true
                            )
                        }
                        CairnSelectChip(
                            label = if (addToQueue) "In Study Queue" else "Add to Queue",
                            selected = addToQueue,
                            onClick = { addToQueue = !addToQueue },
                            isEmberHighlight = true
                        )
                    }
                    OutlinedTextField(
                        value = externalUrl,
                        onValueChange = {
                            externalUrl = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Course Link (optional https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = firstModule,
                        onValueChange = { firstModule = it },
                        label = { Text("First Module Title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = firstLesson,
                        onValueChange = { firstLesson = it },
                        label = { Text("First Lesson Title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showAddCourse = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val hrs = hoursStr.toDoubleOrNull() ?: 2.0
                                val check = CourseAndLearningProgressionEngine.validateCourseInput(title, externalUrl, hrs)
                                if (!check.ok) {
                                    titleError = check.error
                                } else {
                                    viewModel.createCustomCourse(
                                        title = title,
                                        subtitle = subtitle,
                                        providerOrInstructor = provider,
                                        category = category,
                                        difficulty = difficulty,
                                        totalHoursEstimate = hrs,
                                        externalUrl = check.normalizedUrl,
                                        inStudyQueue = addToQueue,
                                        firstModuleTitle = firstModule,
                                        firstLessonTitle = firstLesson
                                    )
                                    showAddCourse = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Create Course") }
                    }
                }
            }
        }
    }

    // === MODAL: LOG COURSE STUDY SESSION ===
    logCourseSessionTarget?.let { (course, preselectedLessonId) ->
        val allLessons = remember(course) {
            course.modules.sortedBy { it.order }.flatMap { it.lessons.sortedBy { l -> l.order } }
        }
        var selectedLessonId by remember(course.id, preselectedLessonId) {
            mutableStateOf(preselectedLessonId ?: allLessons.firstOrNull { !it.completed }?.id)
        }
        var minsStr by remember { mutableStateOf("25") }
        var notes by remember { mutableStateOf("") }
        var recallSummary by remember { mutableStateOf("") }
        var confidence by remember { mutableIntStateOf(4) }
        var markDone by remember { mutableStateOf(true) }
        var saveCard by remember { mutableStateOf(false) }
        var sessionError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { logCourseSessionTarget = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Log Study: ${course.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (allLessons.isNotEmpty()) {
                        Text("Lesson focus", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(allLessons, key = { it.id }) { les ->
                                CairnSelectChip(
                                    label = les.title.take(26),
                                    selected = selectedLessonId == les.id,
                                    onClick = { selectedLessonId = if (selectedLessonId == les.id) null else les.id },
                                    isEmberHighlight = true
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = minsStr,
                        onValueChange = {
                            minsStr = it.filter(Char::isDigit)
                            if (sessionError != null) sessionError = null
                        },
                        label = { Text("Minutes Studied") },
                        isError = sessionError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    sessionError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("Confidence after session", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { score ->
                            CairnSelectChip(
                                label = "$score/5",
                                selected = confidence == score,
                                onClick = { confidence = score },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(
                        value = recallSummary,
                        onValueChange = { recallSummary = it },
                        label = { Text("Key Takeaway (optional, saved for recall)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Study Notes (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (selectedLessonId != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { markDone = !markDone },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = markDone,
                                onCheckedChange = { markDone = it },
                                colors = CheckboxDefaults.colors(checkedColor = style.ember)
                            )
                            Text("Mark selected lesson complete", style = MaterialTheme.typography.bodySmall, color = style.text)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { saveCard = !saveCard },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = saveCard,
                            onCheckedChange = { saveCard = it },
                            colors = CheckboxDefaults.colors(checkedColor = style.ember)
                        )
                        Text("Save takeaway as Memory Card", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { logCourseSessionTarget = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val mins = minsStr.toIntOrNull() ?: 0
                                val check = CourseAndLearningProgressionEngine.validateCourseSessionInput(mins)
                                if (!check.ok) {
                                    sessionError = check.error
                                } else {
                                    viewModel.logCourseStudySession(
                                        courseId = course.id,
                                        lessonId = selectedLessonId,
                                        durationMinutes = mins,
                                        notes = notes.takeIf { it.isNotBlank() },
                                        recallSummary = recallSummary.takeIf { it.isNotBlank() },
                                        confidenceRating = confidence,
                                        markLessonComplete = markDone,
                                        saveToRecallCards = saveCard
                                    )
                                    logCourseSessionTarget = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Log Session") }
                    }
                }
            }
        }
    }

    // === MODAL: ADD MODULE TO COURSE ===
    addModuleForCourse?.let { crs ->
        var modTitle by remember { mutableStateOf("") }
        var modSummary by remember { mutableStateOf("") }
        var titleError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { addModuleForCourse = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Module",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(crs.title, style = MaterialTheme.typography.labelSmall, color = style.text2)
                    OutlinedTextField(
                        value = modTitle,
                        onValueChange = {
                            modTitle = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Module Title") },
                        isError = titleError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    titleError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(
                        value = modSummary,
                        onValueChange = { modSummary = it },
                        label = { Text("Summary (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { addModuleForCourse = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val check = CourseAndLearningProgressionEngine.validateModuleInput(modTitle)
                                if (!check.ok) {
                                    titleError = check.error
                                } else {
                                    viewModel.addCourseModule(crs.id, modTitle, modSummary)
                                    expandedCourseId = crs.id
                                    addModuleForCourse = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Add Module") }
                    }
                }
            }
        }
    }

    // === MODAL: ADD LESSON TO COURSE ===
    addLessonForCourse?.let { crs ->
        var selectedModId by remember(crs.id) { mutableStateOf(crs.modules.firstOrNull()?.id) }
        var lessonTitle by remember { mutableStateOf("") }
        var durStr by remember { mutableStateOf("20") }
        var lessonType by remember { mutableStateOf("video") }
        var keyConcept by remember { mutableStateOf("") }
        var practicalExercise by remember { mutableStateOf("") }
        var titleError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { addLessonForCourse = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Lesson",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(crs.title, style = MaterialTheme.typography.labelSmall, color = style.text2)
                    if (crs.modules.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(crs.modules, key = { it.id }) { mod ->
                                CairnSelectChip(
                                    label = mod.title.take(24),
                                    selected = selectedModId == mod.id,
                                    onClick = { selectedModId = mod.id },
                                    isEmberHighlight = true
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = lessonTitle,
                        onValueChange = {
                            lessonTitle = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Lesson Title") },
                        isError = titleError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    titleError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = durStr,
                            onValueChange = { durStr = it.filter(Char::isDigit) },
                            label = { Text("Minutes") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.5f)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("video", "reading", "practice", "project", "quiz").forEach { kind ->
                            CairnSelectChip(
                                label = kind.replaceFirstChar { it.uppercase() },
                                selected = lessonType == kind,
                                onClick = { lessonType = kind },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(
                        value = keyConcept,
                        onValueChange = { keyConcept = it },
                        label = { Text("Key Idea (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = practicalExercise,
                        onValueChange = { practicalExercise = it },
                        label = { Text("Practical Exercise (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { addLessonForCourse = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val mins = durStr.toIntOrNull() ?: 20
                                val check = CourseAndLearningProgressionEngine.validateLessonInput(lessonTitle, mins)
                                if (!check.ok) {
                                    titleError = check.error
                                } else {
                                    viewModel.addCourseLesson(
                                        courseId = crs.id,
                                        moduleId = selectedModId,
                                        title = lessonTitle,
                                        durationMinutes = mins,
                                        lessonType = lessonType,
                                        keyConcept = keyConcept,
                                        practicalExercise = practicalExercise
                                    )
                                    expandedCourseId = crs.id
                                    addLessonForCourse = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Add Lesson") }
                    }
                }
            }
        }
    }

    logReadingBook?.let { bk ->
        var endPageStr by remember { mutableStateOf((bk.pagesRead + 20).coerceAtMost(max(bk.totalPages, bk.pagesRead + 20)).toString()) }
        var minsStr by remember { mutableStateOf("25") }
        var quote by remember { mutableStateOf("") }
        var sessionError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { logReadingBook = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Log Reading: ${bk.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        "Current progress: ${bk.pagesRead} / ${bk.totalPages} pages",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = endPageStr,
                            onValueChange = {
                                endPageStr = it.filter(Char::isDigit)
                                if (sessionError != null) sessionError = null
                            },
                            label = { Text("Ended On Page") },
                            isError = sessionError != null,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minsStr,
                            onValueChange = {
                                minsStr = it.filter(Char::isDigit)
                                if (sessionError != null) sessionError = null
                            },
                            label = { Text("Minutes") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    sessionError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(value = quote, onValueChange = { quote = it }, label = { Text("Favorite Quote / Insight") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { logReadingBook = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val endPage = endPageStr.toIntOrNull()
                                val mins = minsStr.toIntOrNull() ?: 0
                                if (endPage == null) {
                                    sessionError = "Enter a valid ending page number."
                                } else {
                                    val check = LibraryResourceEngine.validateReadingSessionInput(bk.pagesRead, endPage, bk.totalPages, mins)
                                    if (!check.ok) {
                                        sessionError = check.error
                                    } else {
                                        viewModel.logBookReadingSession(
                                            bookId = bk.id,
                                            pagesRead = (endPage - bk.pagesRead).coerceAtLeast(0),
                                            durationMinutes = mins,
                                            quote = quote.takeIf { it.isNotBlank() }
                                        )
                                        logReadingBook = null
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    addChapterForBook?.let { bk ->
        var chTitle by remember { mutableStateOf("") }
        var chSummary by remember { mutableStateOf("") }
        var chExercise by remember { mutableStateOf("") }
        var chError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { addChapterForBook = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Chapter",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        bk.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = chTitle,
                        onValueChange = {
                            chTitle = it
                            if (chError != null) chError = null
                        },
                        label = { Text("Chapter Title") },
                        isError = chError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    chError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(
                        value = chSummary,
                        onValueChange = { chSummary = it },
                        label = { Text("Summary / Key Idea (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = chExercise,
                        onValueChange = { chExercise = it },
                        label = { Text("Practical Exercise (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { addChapterForBook = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val check = LibraryResourceEngine.validateBookChapterInput(chTitle, chSummary, chExercise)
                                if (!check.ok) {
                                    chError = check.error
                                } else {
                                    viewModel.addBookChapter(
                                        bookId = bk.id,
                                        title = chTitle,
                                        summary = chSummary,
                                        practicalExercise = chExercise
                                    )
                                    expandedBookId = bk.id
                                    addChapterForBook = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Add Chapter") }
                    }
                }
            }
        }
    }

    if (showAddBook) {
        var title by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var pages by remember { mutableStateOf("250") }
        var initialRead by remember { mutableStateOf("0") }
        var externalUrl by remember { mutableStateOf("") }
        var draftChapterTitle by remember { mutableStateOf("") }
        var draftChapterSummary by remember { mutableStateOf("") }
        var draftChapters by remember { mutableStateOf<List<BookChapter>>(emptyList()) }
        var titleError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { showAddBook = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Book",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Title") },
                        isError = titleError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    titleError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pages,
                            onValueChange = { pages = it.filter(Char::isDigit) },
                            label = { Text("Total Pages") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = initialRead,
                            onValueChange = { initialRead = it.filter(Char::isDigit) },
                            label = { Text("Pages Read") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = externalUrl,
                        onValueChange = {
                            externalUrl = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Reference URL (optional https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CairnSunkenBox {
                        Text(
                            "CHAPTERS (OPTIONAL)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = draftChapterTitle,
                                onValueChange = { draftChapterTitle = it },
                                label = { Text("Chapter Title") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            CairnSecondaryButton(
                                onClick = {
                                    val check = LibraryResourceEngine.validateBookChapterInput(draftChapterTitle, draftChapterSummary)
                                    if (!check.ok) {
                                        titleError = check.error
                                    } else {
                                        draftChapters = draftChapters + LibraryResourceEngine.buildBookChapter(
                                            index = draftChapters.size + 1,
                                            title = draftChapterTitle,
                                            summary = draftChapterSummary
                                        )
                                        draftChapterTitle = ""
                                        draftChapterSummary = ""
                                        titleError = null
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text("+ Add")
                            }
                        }
                        OutlinedTextField(
                            value = draftChapterSummary,
                            onValueChange = { draftChapterSummary = it },
                            label = { Text("Chapter Summary / Key Idea (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (draftChapters.isNotEmpty()) {
                            draftChapters.forEachIndexed { idx, ch ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            "${idx + 1}. ${ch.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text
                                        )
                                        if (ch.summary.isNotBlank()) {
                                            Text(
                                                ch.summary,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.text2
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { draftChapters = draftChapters.filterNot { it.id == ch.id } },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Trash2, contentDescription = "Remove ${ch.title}", tint = style.danger, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showAddBook = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val total = pages.toIntOrNull()
                                val readStart = initialRead.toIntOrNull() ?: 0
                                val check = LibraryResourceEngine.validateCustomBookInput(title, total, readStart, externalUrl)
                                if (!check.ok) {
                                    titleError = check.error
                                } else {
                                    val pendingChapters = if (draftChapterTitle.trim().isNotEmpty()) {
                                        draftChapters + LibraryResourceEngine.buildBookChapter(
                                            index = draftChapters.size + 1,
                                            title = draftChapterTitle,
                                            summary = draftChapterSummary
                                        )
                                    } else draftChapters
                                    viewModel.addCustomBook(
                                        title = title.trim(),
                                        author = author.trim(),
                                        totalPages = total ?: 250,
                                        category = "Self-Growth",
                                        initialPagesRead = readStart,
                                        externalUrl = check.normalizedUrl,
                                        chapters = pendingChapters
                                    )
                                    showAddBook = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Add") }
                    }
                }
            }
        }
    }

    if (showAddVideo) {
        var title by remember { mutableStateOf("") }
        var instructor by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var titleError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { showAddVideo = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Masterclass Video",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Title") },
                        isError = titleError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    titleError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("Instructor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = url,
                        onValueChange = {
                            url = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Video URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showAddVideo = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val check = LibraryResourceEngine.validateMasterclassInput(title, url)
                                if (!check.ok) {
                                    titleError = check.error
                                } else {
                                    viewModel.addMasterclassVideo(title.trim(), instructor.trim(), check.normalizedUrl, "Masterclass")
                                    showAddVideo = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Add") }
                    }
                }
            }
        }
    }
}

// === HUB 10: EXPLORATIONS BUCKET LIST ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExplorationsHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val today = remember { DateTimeUtils.todayStr() }
    var showAdd by remember { mutableStateOf(false) }
    var expandedExpIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var scheduleExpItem by remember { mutableStateOf<ExplorationItem?>(null) }
    var expQuery by rememberSaveable { mutableStateOf("") }
    var expStatusFilter by rememberSaveable { mutableStateOf("all") }
    val list = appState.explorationItems.orEmpty()
    val filteredList = remember(list, expQuery, expStatusFilter) {
        val q = expQuery.trim().lowercase()
        list.filter { item ->
            val converted = item.status == "converted_to_goal"
            val statusOk = when (expStatusFilter) {
                "open" -> !converted
                "converted" -> converted
                else -> true
            }
            val queryOk = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.motivation.lowercase().contains(q) ||
                item.location.orEmpty().lowercase().contains(q) ||
                item.notes.lowercase().contains(q)
            statusOk && queryOk
        }
    }
    val expScience = remember(list) { GrowthScienceEngine.computeExplorationScience(list) }

    val joyPal = style.categoryPalette("joy")
    SanctuarySectionCard(
        title = "Things I Want To Do",
        categoryKey = "joy",
        icon = CairnIcons.Lightbulb,
        actionLabel = "+ Idea",
        onAction = { showAdd = true }
    ) {
        Text(
            text = "Independent wishlist of places, experiences, ideas, and side projects. Keep items here freely or convert to a goal only when ready.",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnStatPill(
                label = expScience.ambidexterityLabel,
                value = "${expScience.explorationSharePct}%",
                categoryKey = "joy",
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Questions Solved",
                value = "${expScience.resolvedQuestions}/${expScience.totalQuestions}",
                categoryKey = "learning",
                modifier = Modifier.weight(1f)
            )
        }
        if (list.isNotEmpty()) {
            CairnSearchField(
                query = expQuery,
                onQueryChange = { expQuery = it },
                placeholder = "Search places, experiences, ideas…"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("all" to "All (${list.size})", "open" to "Open", "converted" to "Converted").forEach { (id, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = expStatusFilter == id,
                        onClick = { expStatusFilter = id },
                        categoryKey = if (id == "converted") "health" else "joy"
                    )
                }
            }
        }
        if (filteredList.isEmpty()) {
            CairnEmptyState(
                title = if (list.isEmpty()) "Curiosity incubator" else "No matching ideas",
                message = if (list.isEmpty()) {
                    "Capture places to visit, experiences, or dream projects — research freely and convert to goals only when you choose."
                } else {
                    "Try clearing your search or switching the status filter."
                },
                icon = CairnIcons.Sparkles,
                categoryKey = "joy"
            )
        }
        var confirmDeleteExpId by remember { mutableStateOf<String?>(null) }
        filteredList.forEach { item ->
            val converted = item.status == "converted_to_goal"
            val isExpanded = item.id in expandedExpIds
            val resolvedCount = item.researchQuestions.count { it.resolved }
            val subtaskDoneCount = item.subtasks.count { it.completed }
            CairnSunkenBox(
                borderColor = if (converted) style.ok.copy(alpha = 0.45f) else joyPal.border
            ) {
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
                            CategoryIconTile(
                                category = if (converted) "health" else "joy",
                                size = CategoryTileSize.SM
                            ) { tint ->
                                Icon(CairnIcons.Lightbulb, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                            }
                            Text(item.title, fontWeight = FontWeight.SemiBold, color = style.text)
                        }
                        if (item.motivation.isNotBlank()) {
                            Text(item.motivation, style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                        val metaBits = buildList {
                            item.location?.takeIf { it.isNotBlank() }?.let { add(it) }
                            item.timeEstimateMinutes?.let { add("${it}m") }
                            item.estimatedCost?.let { add("${it.roundToInt()} cost") }
                            add("${resolvedCount}/${item.researchQuestions.size} Qs")
                            add("${subtaskDoneCount}/${item.subtasks.size} steps")
                        }
                        Text(
                            metaBits.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                    }
                    if (converted) {
                        CairnStatusDot(
                            label = "Converted",
                            tone = CairnStatusTone.COMPLETED
                        )
                    } else {
                        CairnSecondaryButton(
                            onClick = {
                                expandedExpIds = if (isExpanded) expandedExpIds - item.id else expandedExpIds + item.id
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(if (isExpanded) "Collapse" else "Workspace", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (converted) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        CairnSecondaryButton(
                            onClick = {
                                expandedExpIds = if (isExpanded) expandedExpIds - item.id else expandedExpIds + item.id
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text(if (isExpanded) "Hide Workspace" else "Open Workspace", style = MaterialTheme.typography.labelSmall) }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!converted) {
                        CairnPrimaryButton(
                            onClick = { viewModel.convertExplorationToKind(item.id, "roadmap_goal") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.Compass, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("To Roadmap", fontSize = 11.sp)
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.convertExplorationToKind(item.id, "progression_target") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text("To Target", style = MaterialTheme.typography.labelSmall) }
                        CairnSecondaryButton(
                            onClick = { viewModel.convertExplorationToGoal(item.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text("Connected Goal", style = MaterialTheme.typography.labelSmall) }
                    }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.launchExplorationMicroPilot(item.id)
                            onNavigate(SanctuaryRoute.TIME_BLOCK)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Launch 7d Pilot", style = MaterialTheme.typography.labelSmall) }
                    CairnSecondaryButton(
                        onClick = { scheduleExpItem = item },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Schedule", style = MaterialTheme.typography.labelSmall) }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.openJournalWithLink(
                                JournalEntityLink("exploration", item.id, item.title),
                                JournalEntryType.STUDY_NOTE.id
                            )
                            onNavigate(SanctuaryRoute.REFLECT)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Journal", style = MaterialTheme.typography.labelSmall) }
                    if (confirmDeleteExpId == item.id) {
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.deleteExploration(item.id)
                                confirmDeleteExpId = null
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text("Confirm Delete", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                    } else {
                        IconButton(
                            onClick = { confirmDeleteExpId = item.id },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(CairnIcons.Trash2, contentDescription = "Delete ${item.title}", tint = style.danger, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (isExpanded) {
                    CairnEditorialDivider()
                    // 1. Research Questions
                    var newQ by remember(item.id) { mutableStateOf("") }
                    Text(
                        "Research questions (${resolvedCount}/${item.researchQuestions.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    item.researchQuestions.forEach { rq ->
                        var answerDraft by remember(rq.id, rq.answer) { mutableStateOf(rq.answer.orEmpty()) }
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = style.surface,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                        val nextQs = item.researchQuestions.map {
                                            if (it.id == rq.id) it.copy(resolved = !it.resolved) else it
                                        }
                                        viewModel.updateExplorationItem(item.copy(researchQuestions = nextQs))
                                    },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = rq.resolved,
                                        onCheckedChange = { checked ->
                                            val nextQs = item.researchQuestions.map {
                                                if (it.id == rq.id) it.copy(resolved = checked) else it
                                            }
                                            viewModel.updateExplorationItem(item.copy(researchQuestions = nextQs))
                                        }
                                    )
                                    Text(
                                        rq.question,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = if (rq.resolved) style.ok else style.text,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = answerDraft,
                                    onValueChange = { answerDraft = it },
                                    label = { Text("Findings / Answer") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            val nextQs = item.researchQuestions.map {
                                                if (it.id == rq.id) it.copy(answer = answerDraft.trim(), resolved = answerDraft.isNotBlank() || it.resolved) else it
                                            }
                                            viewModel.updateExplorationItem(item.copy(researchQuestions = nextQs))
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Save Answer", style = MaterialTheme.typography.labelSmall) }
                                    if (answerDraft.isNotBlank()) {
                                        CairnSecondaryButton(
                                            onClick = {
                                                viewModel.addLearnedItem(
                                                    title = "${item.title}: ${rq.question}",
                                                    takeaway = answerDraft.trim(),
                                                    pillarId = "learn",
                                                    category = "Exploration",
                                                    prompt = rq.question,
                                                    answer = answerDraft.trim()
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) { Text("Save as SM-2 Card", style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newQ,
                            onValueChange = { newQ = it },
                            label = { Text("Add Research Question") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        CairnSecondaryButton(
                            onClick = {
                                if (newQ.isNotBlank()) {
                                    val nextQs = item.researchQuestions + ResearchQuestion(
                                        id = DateTimeUtils.nextUniqueId("rq"),
                                        question = newQ.trim(),
                                        resolved = false
                                    )
                                    viewModel.updateExplorationItem(item.copy(researchQuestions = nextQs))
                                    newQ = ""
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) { Text("+ Q") }
                    }

                    // 2. Subtasks Checklist
                    var newStep by remember(item.id) { mutableStateOf("") }
                    Text(
                        "Subtasks ($subtaskDoneCount/${item.subtasks.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    item.subtasks.forEach { st ->
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                val nextSubs = item.subtasks.map {
                                    if (it.id == st.id) it.copy(completed = !it.completed) else it
                                }
                                viewModel.updateExplorationItem(item.copy(subtasks = nextSubs))
                            },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Checkbox(
                                checked = st.completed,
                                onCheckedChange = { checked ->
                                    val nextSubs = item.subtasks.map {
                                        if (it.id == st.id) it.copy(completed = checked) else it
                                    }
                                    viewModel.updateExplorationItem(item.copy(subtasks = nextSubs))
                                }
                            )
                            Text(
                                st.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (st.completed) style.text2 else style.text,
                                textDecoration = if (st.completed) TextDecoration.LineThrough else null,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newStep,
                            onValueChange = { newStep = it },
                            label = { Text("Add Step / Subtask") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        CairnSecondaryButton(
                            onClick = {
                                if (newStep.isNotBlank()) {
                                    val nextSubs = item.subtasks + ExplorationSubtask(
                                        id = DateTimeUtils.nextUniqueId("sub"),
                                        title = newStep.trim(),
                                        completed = false
                                    )
                                    viewModel.updateExplorationItem(item.copy(subtasks = nextSubs))
                                    newStep = ""
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) { Text("+ Step") }
                    }

                    // 3. Saved Resources
                    var resTitle by remember(item.id) { mutableStateOf("") }
                    var resUrl by remember(item.id) { mutableStateOf("") }
                    var resError by remember(item.id) { mutableStateOf<String?>(null) }
                    Text(
                        "Saved resources (${item.savedResources.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    item.savedResources.forEach { sr ->
                        val urlOk = !sr.url.isNullOrBlank() && LibraryResourceEngine.validateHttpUrl(sr.url, allowEmpty = false).ok
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sr.title.ifBlank { sr.url.orEmpty() },
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            if (urlOk) {
                                CairnSecondaryButton(
                                    onClick = {
                                        val opened = sr.url?.let {
                                            com.selfcarehero.nativeapp.domain.SafeExternalLinkPolicy.openSafeHttpUrl(context, it)
                                        } == true
                                        if (!opened) {
                                            viewModel.showToast("Could not open link on this device.")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) { Text("Open", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = resTitle,
                            onValueChange = {
                                resTitle = it
                                if (resError != null) resError = null
                            },
                            label = { Text("Resource Title") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = resUrl,
                            onValueChange = {
                                resUrl = it
                                if (resError != null) resError = null
                            },
                            label = { Text("https://...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    resError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    CairnSecondaryButton(
                        onClick = {
                            val check = LibraryResourceEngine.validateHttpUrl(resUrl, allowEmpty = true)
                            if (resTitle.isBlank()) {
                                resError = "Enter a resource title."
                            } else if (!check.ok) {
                                resError = check.error
                            } else {
                                val nextRes = item.savedResources + SavedResource(
                                    title = resTitle.trim(),
                                    url = check.normalizedUrl.takeIf { it.isNotBlank() }
                                )
                                viewModel.updateExplorationItem(item.copy(savedResources = nextRes))
                                resTitle = ""
                                resUrl = ""
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("+ Add Resource", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }

    scheduleExpItem?.let { exp ->
        ScheduleEntityBlockDialog(
            title = exp.title,
            defaultDate = exp.desiredDate ?: exp.deadline ?: today,
            defaultTime = "10:00",
            defaultDurationMinutes = exp.timeEstimateMinutes ?: 30,
            onDismiss = { scheduleExpItem = null },
            onConfirm = { dateStr, timeStr, dur, withReminder ->
                viewModel.scheduleEntityTimeBlockAndReminder(
                    title = "Explore: ${exp.title}",
                    category = "learning",
                    dateStr = dateStr,
                    startTime = timeStr,
                    durationMinutes = dur,
                    linkedEntityType = "exploration",
                    linkedEntityId = exp.id,
                    createReminder = withReminder
                )
                scheduleExpItem = null
            }
        )
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var why by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var minsStr by remember { mutableStateOf("") }
        var titleError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { showAdd = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "New Exploration Idea",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Idea / Thing To Do") },
                        isError = titleError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    titleError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = why, onValueChange = { why = it }, label = { Text("Why It Excites You") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (opt.)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            value = minsStr,
                            onValueChange = { minsStr = it.filter(Char::isDigit) },
                            label = { Text("Est. Minutes") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showAdd = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                if (title.isBlank()) {
                                    titleError = "Enter an exploration idea."
                                } else {
                                    viewModel.addExploration(
                                        title = title.trim(),
                                        description = desc.trim(),
                                        motivation = why.trim(),
                                        location = location.trim().takeIf { it.isNotBlank() },
                                        timeEstimateMinutes = minsStr.toIntOrNull()
                                    )
                                    showAdd = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }
}

// === HUB 11: COMPOUNDING METRICS ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompoundingHubSection(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    var showAdd by remember { mutableStateOf(false) }
    var customLogMetric by remember { mutableStateOf<CompoundingMetric?>(null) }
    var selectedPointByMetric by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    val deepPal = style.categoryPalette("deep-work")
    SanctuarySectionCard(
        title = "Compounding Trajectories",
        categoryKey = "deep-work",
        icon = CairnIcons.TrendingUp,
        actionLabel = "+ Metric",
        onAction = { showAdd = true }
    ) {
        CairnCard(
            color = deepPal.soft.copy(alpha = 0.45f),
            borderColor = deepPal.border
        ) {
            CairnSectionTitle(
                title = "Daily Compounding & Habit Rhythm",
                subtitle = "Small daily progress builds steadily over 30–66 days and auto-syncs with linked Targets, Workouts & Reading.",
                categoryKey = "deep-work",
                icon = CairnIcons.Sparkles
            )
        }
        val metrics = appState.compoundingMetrics.orEmpty()
        if (metrics.isEmpty()) {
            Text(
                "Track cumulative compounding curves (essays written, savings, pull-ups, hours).",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
        }
        val goalTitleById = remember(appState.roadmapGoals, appState.connectedGoals) {
            buildMap {
                appState.roadmapGoals.forEach { put(it.id, it.title) }
                appState.connectedGoals.orEmpty().forEach { put(it.id, it.title) }
            }
        }
        var confirmDeleteMetricId by remember { mutableStateOf<String?>(null) }
        metrics.forEach { m ->
            val goalDisplayTitle = goalTitleById[m.goalId] ?: m.goalId
            val analytics = remember(m, today) { GrowthScienceEngine.computeCompoundingAnalytics(m, today) }
            val pct = (analytics.progressPct / 100f).coerceIn(0f, 1f)
            val lineColor = deepPal.main
            val linePath = remember(m.id) { Path() }
            CairnSunkenBox(borderColor = deepPal.border) {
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
                            CategoryIconTile(category = "deep-work", size = CategoryTileSize.SM) { tint ->
                                Icon(CairnIcons.TrendingUp, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                            }
                            Text(goalDisplayTitle, fontWeight = FontWeight.SemiBold, color = style.text)
                        }
                        Text(
                            "${m.currentValue.roundToInt()} / ${m.targetValue.roundToInt()} ${m.unit} (${analytics.progressPct}%)",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSecondaryButton(
                            onClick = { viewModel.logCompoundingDelta(m.id, 1.0) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("+1") }
                        CairnPrimaryButton(
                            onClick = { viewModel.logCompoundingDelta(m.id, 5.0) },
                            containerColor = deepPal.main,
                            contentColor = style.onEmber,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("+5") }
                    }
                }
                Text(
                    text = "Habit automaticity ${analytics.lallyAutomaticityPct}% (${analytics.lallyStageLabel}) · 7d pace ${analytics.velocity7dPerDay}/d · +30d forecast ${analytics.projected30dValue.roundToInt()}${analytics.estimatedDaysToTarget?.let { " · ETA ~${it}d" } ?: ""}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = deepPal.ink
                )
                CairnProgressTrack(
                    progress = pct,
                    indicatorColor = deepPal.main,
                    trackColor = style.lineStrong,
                    modifier = Modifier.fillMaxWidth()
                )
                if (m.cumulativeHistory.size >= 2) {
                    val pts = m.cumulativeHistory.takeLast(12)
                    val maxY = max(1.0, pts.maxOf { it.value })
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .semantics {
                                contentDescription = "$goalDisplayTitle compounding curve: ${m.currentValue.roundToInt()} of ${m.targetValue.roundToInt()} ${m.unit}"
                            }
                    ) {
                        linePath.reset()
                        pts.forEachIndexed { idx, p ->
                            val x = if (pts.size == 1) 0f else (idx.toFloat() / (pts.size - 1)) * size.width
                            val y = size.height - ((p.value / maxY).toFloat() * size.height * 0.85f)
                            if (idx == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
                            drawCircle(color = lineColor, radius = 4f, center = Offset(x, y))
                        }
                        drawPath(path = linePath, color = lineColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
                    }
                    val recentPts = pts.takeLast(5)
                    val selectedIdx = selectedPointByMetric[m.id] ?: (recentPts.size - 1)
                    val safeIdx = selectedIdx.coerceIn(0, recentPts.size - 1)
                    val inspected = recentPts[safeIdx]
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        recentPts.forEachIndexed { idx, p ->
                            CairnSelectChip(
                                label = p.date.takeLast(5),
                                selected = idx == safeIdx,
                                onClick = { selectedPointByMetric = selectedPointByMetric + (m.id to idx) },
                                isEmberHighlight = true
                            )
                        }
                    }
                    Text(
                        text = "${inspected.date}: +${inspected.delta.roundToInt()} ${m.unit} -> Total ${inspected.value.roundToInt()} ${m.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = { customLogMetric = m },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("+ Custom Log", style = MaterialTheme.typography.labelSmall) }
                    val activeHabits = appState.nodes.take(3)
                    if (activeHabits.isNotEmpty()) {
                        val linkedHabit = activeHabits.firstOrNull { it.id == m.linkedHabitId }
                        CairnSecondaryButton(
                            onClick = {
                                val nextIdx = if (linkedHabit == null) 0 else (activeHabits.indexOfFirst { it.id == linkedHabit.id } + 1)
                                val nextHabitId = if (nextIdx >= activeHabits.size) null else activeHabits[nextIdx].id
                                viewModel.linkCompoundingMetricToHabit(m.id, nextHabitId)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text(linkedHabit?.let { "Linked: ${it.n.take(12)}" } ?: "Link Habit", style = MaterialTheme.typography.labelSmall) }
                    }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.openJournalWithLink(
                                JournalEntityLink("goal", m.id, goalDisplayTitle),
                                JournalEntryType.STUDY_NOTE.id
                            )
                            onNavigate(SanctuaryRoute.REFLECT)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Reflect Trajectory", style = MaterialTheme.typography.labelSmall) }
                    if (confirmDeleteMetricId == m.id) {
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.deleteCompoundingMetric(m.id)
                                confirmDeleteMetricId = null
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text("Confirm Delete", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                    } else {
                        IconButton(
                            onClick = { confirmDeleteMetricId = m.id },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(CairnIcons.Trash2, contentDescription = "Delete $goalDisplayTitle", tint = style.danger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    customLogMetric?.let { metric ->
        var deltaStr by remember { mutableStateOf("10") }
        var dateStr by remember { mutableStateOf(today) }
        var formError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { customLogMetric = null }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Log Compounding Entry",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        "${metric.goalId} (${metric.unit})",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = deltaStr,
                        onValueChange = {
                            deltaStr = it
                            if (formError != null) formError = null
                        },
                        label = { Text("Amount to add (${metric.unit})") },
                        isError = formError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        label = { Text("Entry Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    formError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { customLogMetric = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val parsed = deltaStr.trim().toDoubleOrNull()
                                if (parsed == null || parsed <= 0.0) {
                                    formError = "Enter a positive value greater than 0."
                                } else {
                                    viewModel.logCompoundingDelta(metric.id, parsed, dateStr.trim().takeIf { it.isNotBlank() })
                                    customLogMetric = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Log") }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("reps") }
        var target by remember { mutableStateOf("1000") }
        var titleError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { showAdd = false }) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "New Compounding Metric",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Goal Name") },
                        isError = titleError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    titleError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Cumulative Target") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { showAdd = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                if (title.isBlank()) {
                                    titleError = "Enter a metric goal name."
                                } else {
                                    viewModel.addCompoundingMetric(title.trim(), unit.ifBlank { "units" }, target.toDoubleOrNull() ?: 100.0)
                                    showAdd = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Create") }
                    }
                }
            }
        }
    }
}



private fun iconForGrowthHub(hub: GrowthHub): ImageVector = when (hub) {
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

