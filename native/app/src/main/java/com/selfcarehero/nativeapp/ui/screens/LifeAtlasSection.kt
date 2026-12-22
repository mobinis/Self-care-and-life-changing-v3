package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.LifeAtlasBlueprint
import com.selfcarehero.nativeapp.domain.LifeAtlasCatalog
import com.selfcarehero.nativeapp.domain.LifeAtlasDueState
import com.selfcarehero.nativeapp.domain.LifeAtlasEngine
import com.selfcarehero.nativeapp.domain.LifeAtlasEntry
import com.selfcarehero.nativeapp.domain.LifeAtlasItemSnapshot
import com.selfcarehero.nativeapp.domain.LifeAtlasSummary
import com.selfcarehero.nativeapp.domain.LifeAtlasViewFilter
import com.selfcarehero.nativeapp.domain.LifeCadence
import com.selfcarehero.nativeapp.domain.LifePriority
import com.selfcarehero.nativeapp.domain.LifeRealm
import com.selfcarehero.nativeapp.domain.LifeTrackerType
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSegmentBar
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.components.lifeRealmCategoryKey
import com.selfcarehero.nativeapp.ui.deleteLifeAtlasEntry
import com.selfcarehero.nativeapp.ui.deleteLifeAtlasItem
import com.selfcarehero.nativeapp.ui.installLifeAtlasBlueprint
import com.selfcarehero.nativeapp.ui.installLifeAtlasStarterPack
import com.selfcarehero.nativeapp.ui.logLifeAtlasProgress
import com.selfcarehero.nativeapp.ui.openJournalForLifeAtlasItem
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.saveLifeAtlasItem
import com.selfcarehero.nativeapp.ui.scheduleLifeAtlasTimeBlock
import com.selfcarehero.nativeapp.ui.setLifeAtlasArchived
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOk
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import com.selfcarehero.nativeapp.ui.toggleLifeAtlasPinned

/**
 * Stateful host wrapper connecting Life Atlas to SanctuaryViewModel and cross-hub navigation.
 */
@Composable
fun LifeAtlasHubSection(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onSelectGrowthHub: (GrowthHub) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSurface by rememberSaveable { mutableStateOf("ledger") } // "ledger" | "catalog"
    var selectedRealmId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedViewId by rememberSaveable { mutableStateOf(LifeAtlasViewFilter.ALL.id) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var workspaceItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateEditor by rememberSaveable { mutableStateOf(false) }

    val selectedRealm = remember(selectedRealmId) {
        selectedRealmId?.let { id -> LifeRealm.entries.firstOrNull { it.id == id } }
    }
    val selectedView = remember(selectedViewId) {
        LifeAtlasViewFilter.entries.firstOrNull { it.id == selectedViewId } ?: LifeAtlasViewFilter.ALL
    }
    val lowEnergyOnly = appState.mvdModeEnabled == true || appState.lowEnergyMode

    val summary = remember(appState, today, selectedRealm, selectedView, searchQuery, lowEnergyOnly) {
        LifeAtlasEngine.buildSummary(
            appState = appState,
            todayStr = today,
            realmFilter = selectedRealm,
            viewFilter = selectedView,
            searchQuery = searchQuery,
            lowEnergyOnly = lowEnergyOnly
        )
    }

    val catalogMatches = remember(searchQuery, selectedRealm, appState.lifeAtlasItems) {
        LifeAtlasEngine.searchCatalog(
            query = searchQuery,
            realmFilter = selectedRealm,
            existingItems = appState.lifeAtlasItems.orEmpty()
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (selectedRealm == LifeRealm.MONEY_ASSETS) {
            MoneyPillarEntryCard(
                appState = appState,
                todayStr = today,
                viewModel = viewModel,
                compactMode = true
            )
        }

        LifeAtlasContent(
            summary = summary,
            catalogMatches = catalogMatches,
            activeSurface = activeSurface,
            selectedRealm = selectedRealm,
            selectedView = selectedView,
            searchQuery = searchQuery,
            lowEnergyOnly = lowEnergyOnly,
            onSurfaceChange = { activeSurface = it },
            onSelectRealm = { selectedRealmId = it?.id },
            onSelectView = { selectedViewId = it.id },
            onSearchQueryChange = { searchQuery = it },
            onOpenCreate = {
                editorTargetId = null
                showCreateEditor = true
            },
            onOpenWorkspace = { workspaceItemId = it },
            onQuickLog = { snap ->
                when (snap.trackerType) {
                    LifeTrackerType.COUNTER, LifeTrackerType.BUDGET_CAP, LifeTrackerType.MASTERY ->
                        viewModel.logLifeAtlasProgress(snap.item.id, delta = snap.item.step)
                    LifeTrackerType.CHECKLIST, LifeTrackerType.CADENCE_DUE ->
                        viewModel.logLifeAtlasProgress(snap.item.id, delta = 1.0)
                    LifeTrackerType.METRIC, LifeTrackerType.COLLECTION ->
                        workspaceItemId = snap.item.id
                }
            },
            onInstallBlueprint = { viewModel.installLifeAtlasBlueprint(it) },
            onInstallStarterPack = { packId ->
                viewModel.installLifeAtlasStarterPack(packId)
                activeSurface = "ledger"
            }
        )
    }

    // Option D Item Workspace Dialog (memoized so typing in dialog never recomputes full ledger)
    val workspaceSnap = remember(workspaceItemId, appState, today) {
        workspaceItemId?.let { id ->
            val allLogs = appState.lifeAtlasLogs.orEmpty()
            val fullSummary = LifeAtlasEngine.buildSummary(
                appState = appState,
                todayStr = today,
                viewFilter = if (appState.lifeAtlasItems.orEmpty().any { it.id == id && it.archived }) {
                    LifeAtlasViewFilter.ARCHIVED
                } else {
                    LifeAtlasViewFilter.ALL
                }
            )
            fullSummary.snapshots.firstOrNull { it.item.id == id }?.let { snap ->
                snap to allLogs.filter { it.itemId == id }.sortedByDescending { it.timestampMs }
            }
        }
    }

    if (workspaceSnap != null) {
        val (snap, entries) = workspaceSnap
        LifeAtlasWorkspaceDialog(
            snapshot = snap,
            entries = entries,
            onDismiss = { workspaceItemId = null },
            onLogEntry = { delta, exact, rating, note ->
                viewModel.logLifeAtlasProgress(
                    itemId = snap.item.id,
                    delta = delta,
                    exactValue = exact,
                    rating = rating,
                    note = note
                )
            },
            onDeleteEntry = { viewModel.deleteLifeAtlasEntry(it) },
            onTogglePin = { viewModel.toggleLifeAtlasPinned(snap.item.id) },
            onEdit = {
                workspaceItemId = null
                editorTargetId = snap.item.id
                showCreateEditor = true
            },
            onToggleArchive = {
                viewModel.setLifeAtlasArchived(snap.item.id, !snap.item.archived)
                workspaceItemId = null
            },
            onDeleteItem = {
                viewModel.deleteLifeAtlasItem(snap.item.id)
                workspaceItemId = null
            },
            onScheduleTimeBlock = {
                viewModel.scheduleLifeAtlasTimeBlock(snap.item)
                workspaceItemId = null
                onNavigate(SanctuaryRoute.TIME_BLOCK)
            },
            onWriteJournalNote = {
                viewModel.openJournalForLifeAtlasItem(snap.item)
                workspaceItemId = null
                onNavigate(SanctuaryRoute.REFLECT)
            },
            onJumpToLinkedSkill = snap.item.linkedNodeId?.let {
                {
                    workspaceItemId = null
                    onSelectGrowthHub(GrowthHub.MINDMAP)
                }
            },
            onJumpToLinkedGoal = snap.item.linkedGoalId?.let {
                {
                    workspaceItemId = null
                    onSelectGrowthHub(GrowthHub.ROADMAP)
                }
            }
        )
    }

    if (showCreateEditor) {
        val editingItem = editorTargetId?.let { id ->
            appState.lifeAtlasItems.orEmpty().firstOrNull { it.id == id }
        }
        val activeSkills = remember(appState.nodes) {
            appState.nodes.filter { it.isArchived != true && it.p != "0" }
        }
        LifeAtlasEditorDialog(
            initialItem = editingItem,
            availableSkills = activeSkills,
            availableGoals = appState.roadmapGoals,
            onDismiss = {
                showCreateEditor = false
                editorTargetId = null
            },
            onSave = { existingId, title, realm, type, cadence, cadenceDays, unit, step, target, dir, prio, tags, note, pinned, nodeId, goalId ->
                viewModel.saveLifeAtlasItem(
                    existingId = existingId,
                    title = title,
                    realm = realm,
                    trackerType = type,
                    cadence = cadence,
                    cadenceDays = cadenceDays,
                    unit = unit,
                    step = step,
                    targetValue = target,
                    direction = dir,
                    priority = prio,
                    tags = tags,
                    note = note,
                    pinned = pinned,
                    linkedNodeId = nodeId,
                    linkedGoalId = goalId
                )
                showCreateEditor = false
                editorTargetId = null
                activeSurface = "ledger"
            }
        )
    }
}

/**
 * Pure, stateless, caller-placeable Life Atlas surface following Compose component design,
 * adaptive 1/2-column layout, keyboard focus hygiene, and accessibility semantics.
 */
@Composable
fun LifeAtlasContent(
    summary: LifeAtlasSummary,
    catalogMatches: List<Pair<LifeAtlasBlueprint, Boolean>>,
    activeSurface: String,
    selectedRealm: LifeRealm?,
    selectedView: LifeAtlasViewFilter,
    searchQuery: String,
    lowEnergyOnly: Boolean,
    onSurfaceChange: (String) -> Unit,
    onSelectRealm: (LifeRealm?) -> Unit,
    onSelectView: (LifeAtlasViewFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenCreate: () -> Unit,
    onOpenWorkspace: (String) -> Unit,
    onQuickLog: (LifeAtlasItemSnapshot) -> Unit,
    onInstallBlueprint: (String) -> Unit,
    onInstallStarterPack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val calmWarn = if (style.isDark) InkEmberDarkWarn else CairnStatusWarn
    val calmPass = if (style.isDark) InkEmberDarkOk else CairnStatusPass
    var showSearch by rememberSaveable { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(showSearch) {
        if (showSearch) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Editorial Header + KPI Pills + Ledger / Catalog Switcher
        val atlasPal = style.categoryPalette("systems")
        CairnCard(borderColor = atlasPal.border) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    CairnSectionTitle(
                        title = "Life Atlas",
                        subtitle = "Track habits, nutrition, vitals, gear & 12 life realms",
                        categoryKey = "systems",
                        icon = CairnIcons.Compass
                    )
                }
                Spacer(Modifier.width(8.dp))
                CairnPrimaryButton(
                    onClick = onOpenCreate,
                    containerColor = style.ember,
                    contentColor = style.onEmber,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Track", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnStatPill(
                    label = "Tracked",
                    value = "${summary.totalActive}",
                    categoryKey = "systems",
                    icon = CairnIcons.Layers,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Attention",
                    value = "${summary.dueOrOverdueCount}",
                    categoryKey = if (summary.dueOrOverdueCount > 0) "health" else "rest",
                    icon = CairnIcons.Bell,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Realms",
                    value = "${summary.realmsCoveredCount}/12",
                    categoryKey = "learning",
                    icon = CairnIcons.Compass,
                    modifier = Modifier.weight(1f)
                )
            }

            CairnSegmentBar(
                items = listOf(
                    "ledger" to "My Ledger (${summary.totalActive})",
                    "catalog" to "Catalog (${summary.totalCatalogBlueprints}+)"
                ),
                selectedValue = activeSurface,
                onSelect = onSurfaceChange
            )

            // Search & Quick Utility Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CairnSecondaryButton(
                    onClick = { showSearch = !showSearch },
                    isActive = showSearch || searchQuery.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(CairnIcons.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "\"$searchQuery\"" else "Search",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (lowEnergyOnly) {
                    CairnTagBadge(
                        text = "MVD · Essentials Only",
                        isEmber = true
                    )
                }
                if (selectedRealm != null) {
                    CairnSecondaryButton(
                        onClick = { onSelectRealm(null) },
                        isActive = true,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Text("${selectedRealm.shortLabel} ×", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = { Text("Search across 1,000+ trackers, notes, tags or realms") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable(role = Role.Button) { onSearchQueryChange("") }
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Clear search query"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(CairnIcons.X, contentDescription = null, tint = style.text2, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
                )
            }

            // 12-Realm Horizontal Strip (color-coded by semantic realm palette)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnSelectChip(
                    label = "All Realms",
                    selected = selectedRealm == null,
                    onClick = { onSelectRealm(null) },
                    categoryKey = "systems",
                    isEmberHighlight = true
                )
                LifeRealm.entries.forEach { realm ->
                    val count = summary.realmCounts[realm] ?: 0
                    val label = if (activeSurface == "ledger" && count > 0) "${realm.shortLabel} ($count)" else realm.shortLabel
                    CairnSelectChip(
                        label = label,
                        icon = iconForLifeRealm(realm),
                        selected = selectedRealm == realm,
                        onClick = { onSelectRealm(if (selectedRealm == realm) null else realm) },
                        categoryKey = lifeRealmCategoryKey(realm.id),
                        isEmberHighlight = true
                    )
                }
            }
        }

        if (activeSurface == "ledger") {
            // 2. Attention / Due Spotlight
            if (summary.attentionSnapshots.isNotEmpty() && selectedView != LifeAtlasViewFilter.ARCHIVED && searchQuery.isBlank()) {
                val warnPal = style.categoryPalette("health")
                CairnCard(borderColor = warnPal.border) {
                    CairnSectionTitle(
                        title = "Needs Attention",
                        subtitle = "Items due today or overdue across your realms",
                        categoryKey = "health",
                        icon = CairnIcons.Bell,
                        badgeText = "${summary.attentionSnapshots.size}"
                    )
                    summary.attentionSnapshots.take(3).forEach { snap ->
                        val rCat = lifeRealmCategoryKey(snap.realm.id)
                        val rPal = style.categoryPalette(rCat)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(style.controlCorner))
                                .background(rPal.soft.copy(alpha = 0.45f))
                                .border(1.dp, rPal.border, RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Button) { onOpenWorkspace(snap.item.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconTile(category = rCat, size = CategoryTileSize.SM) { tint ->
                                    Icon(
                                        imageVector = iconForLifeRealm(snap.realm),
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = snap.item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = style.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${snap.realm.shortLabel} · ${snap.dueBadgeText}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                        color = if (snap.dueState == LifeAtlasDueState.OVERDUE || snap.dueState == LifeAtlasDueState.CAP_EXCEEDED) {
                                            calmWarn
                                        } else {
                                            rPal.ink
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            CairnSecondaryButton(
                                onClick = { onQuickLog(snap) },
                                isActive = true,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(quickActionLabelFor(snap), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // 3. View Filter Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LifeAtlasViewFilter.entries.forEach { vf ->
                    val suffix = when (vf) {
                        LifeAtlasViewFilter.DUE -> if (summary.dueOrOverdueCount > 0) " (${summary.dueOrOverdueCount})" else ""
                        LifeAtlasViewFilter.PINNED -> if (summary.pinnedCount > 0) " (${summary.pinnedCount})" else ""
                        LifeAtlasViewFilter.ARCHIVED -> if (summary.totalArchived > 0) " (${summary.totalArchived})" else ""
                        else -> ""
                    }
                    CairnSelectChip(
                        label = "${vf.label}$suffix",
                        selected = selectedView == vf,
                        onClick = { onSelectView(vf) }
                    )
                }
            }

            // 4. Ledger Items (Adaptive 1-column mobile / 2-column tablet grid)
            if (summary.snapshots.isEmpty()) {
                CairnCard {
                    Text(
                        text = if (summary.totalActive == 0) "Build Your Personal Life Atlas" else "No matching trackers",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (summary.totalActive == 0) {
                            "Track everything Cairn's core hubs don't cover yet—from bills, renewals, health vitals, car maintenance, and gear inventory to language drills, mental models, films, and custom metrics."
                        } else {
                            "Adjust your realm, filter, or search query—or add a custom tracker."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    if (summary.totalActive == 0) {
                        CairnSectionTitle(
                            title = "One-Tap Starter Packs",
                            categoryKey = "joy",
                            icon = CairnIcons.Sparkles
                        )
                        LifeAtlasCatalog.starterPacks.take(3).forEach { pack ->
                            StarterPackRow(
                                title = pack.title,
                                subtitle = pack.subtitle,
                                count = pack.blueprintIds.size,
                                onInstall = { onInstallStarterPack(pack.id) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnSecondaryButton(
                            onClick = { onSurfaceChange("catalog") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Browse ${summary.totalCatalogBlueprints} Blueprints")
                        }
                        CairnPrimaryButton(
                            onClick = onOpenCreate,
                            containerColor = style.ember,
                            contentColor = style.onEmber,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Create Custom")
                        }
                    }
                }
            } else {
                var visibleLimit by rememberSaveable(selectedRealm?.id, selectedView.id, searchQuery) {
                    mutableIntStateOf(40)
                }
                val visibleSnapshots = remember(summary.snapshots, visibleLimit) {
                    summary.snapshots.take(visibleLimit)
                }
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth >= 640.dp) 2 else 1
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        visibleSnapshots.chunked(columns).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { snap ->
                                    LifeAtlasLedgerCard(
                                        snapshot = snap,
                                        calmPass = calmPass,
                                        calmWarn = calmWarn,
                                        onOpenWorkspace = { onOpenWorkspace(snap.item.id) },
                                        onQuickLog = { onQuickLog(snap) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size < columns) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        if (summary.snapshots.size > visibleSnapshots.size) {
                            val remaining = summary.snapshots.size - visibleSnapshots.size
                            CairnSecondaryButton(
                                onClick = { visibleLimit += 40 },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Show more (${visibleSnapshots.size} of ${summary.snapshots.size} · $remaining remaining)",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // 5. Catalog Mode: Starter Packs + Searchable Blueprints
            if (searchQuery.isBlank() && selectedRealm == null) {
                CairnCard(borderColor = style.categoryPalette("joy").border) {
                    CairnSectionTitle(
                        title = "Curated Starter Packs",
                        subtitle = "Install balanced tracker bundles across life realms in one tap",
                        categoryKey = "joy",
                        icon = CairnIcons.Sparkles
                    )
                    LifeAtlasCatalog.starterPacks.forEach { pack ->
                        StarterPackRow(
                            title = pack.title,
                            subtitle = pack.subtitle,
                            count = pack.blueprintIds.size,
                            onInstall = { onInstallStarterPack(pack.id) }
                        )
                    }
                }
            }

            CairnCard {
                CairnSectionTitle(
                    title = "Blueprint Library",
                    subtitle = "12 Realms · 7 Mechanics",
                    categoryKey = "learning",
                    icon = CairnIcons.BookOpen,
                    badgeText = "${catalogMatches.size}"
                )

                if (catalogMatches.isEmpty()) {
                    Text(
                        text = "No blueprint matches \"$searchQuery\". Create it as a custom tracker in one tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    CairnPrimaryButton(
                        onClick = onOpenCreate,
                        containerColor = style.ember,
                        contentColor = style.onEmber
                    ) {
                        Text("Create \"$searchQuery\" Tracker")
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth >= 640.dp) 2 else 1
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            catalogMatches.chunked(columns).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { (bp, installed) ->
                                        BlueprintCatalogRow(
                                            blueprint = bp,
                                            installed = installed,
                                            onInstall = { onInstallBlueprint(bp.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size < columns) {
                                        Spacer(Modifier.weight(1f))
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

@Composable
private fun LifeAtlasLedgerCard(
    snapshot: LifeAtlasItemSnapshot,
    calmPass: androidx.compose.ui.graphics.Color,
    calmWarn: androidx.compose.ui.graphics.Color,
    onOpenWorkspace: () -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val item = snapshot.item
    val realmCat = lifeRealmCategoryKey(snapshot.realm.id)
    val realmPal = style.categoryPalette(realmCat)
    val dueColor = when (snapshot.dueState) {
        LifeAtlasDueState.OVERDUE, LifeAtlasDueState.CAP_EXCEEDED -> calmWarn
        LifeAtlasDueState.DUE_TODAY -> realmPal.main
        LifeAtlasDueState.ON_TRACK -> calmPass
        else -> style.text2
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(style.cardCorner))
            .clickable(role = Role.Button, onClick = onOpenWorkspace)
            .semantics {
                role = Role.Button
                contentDescription = "${item.title}, ${snapshot.realm.label}, ${snapshot.primaryDisplayValue}, ${snapshot.dueBadgeText}"
            },
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surface,
        border = BorderStroke(
            1.dp,
            if (item.pinned) realmPal.main.copy(alpha = 0.65f) else realmPal.border.copy(alpha = 0.55f)
        ),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconTile(category = realmCat, size = CategoryTileSize.MD) { tint ->
                        Icon(
                            imageVector = iconForLifeRealm(snapshot.realm),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${snapshot.realm.shortLabel} · ${snapshot.trackerType.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = realmPal.ink.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                CairnSecondaryButton(
                    onClick = onQuickLog,
                    isActive = snapshot.dueState == LifeAtlasDueState.OVERDUE || snapshot.dueState == LifeAtlasDueState.DUE_TODAY,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = quickActionLabelFor(snapshot),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = snapshot.primaryDisplayValue,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.Bold,
                        color = style.text
                    )
                    val meta = buildList {
                        add(snapshot.dueBadgeText)
                        if (snapshot.streakCount > 1) add("${snapshot.streakCount} streak")
                        snapshot.trendDeltaLabel?.let { add(it) }
                        snapshot.masteryStageLabel?.let { add(it) }
                    }.joinToString(" · ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = dueColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (snapshot.recentSparkline.size >= 2) {
                    LifeAtlasSparkline(
                        points = snapshot.recentSparkline,
                        strokeColor = realmPal.main,
                        modifier = Modifier.size(width = 72.dp, height = 26.dp)
                    )
                }
            }

            if (snapshot.trackerType == LifeTrackerType.COUNTER ||
                snapshot.trackerType == LifeTrackerType.MASTERY ||
                snapshot.trackerType == LifeTrackerType.BUDGET_CAP ||
                (snapshot.trackerType == LifeTrackerType.METRIC && item.targetValue != null)
            ) {
                CairnProgressTrack(
                    progress = snapshot.progressRatio.coerceIn(0f, 1f),
                    indicatorColor = if (snapshot.dueState == LifeAtlasDueState.CAP_EXCEEDED) calmWarn else realmPal.main,
                    trackColor = realmPal.soft,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (snapshot.linkedSummary != null) {
                Text(
                    text = snapshot.linkedSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = realmPal.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StarterPackRow(
    title: String,
    subtitle: String,
    count: Int,
    onInstall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val packPal = style.categoryPalette("joy")
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.controlCorner),
        color = packPal.soft.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, packPal.border),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIconTile(category = "joy", size = CategoryTileSize.SM) { tint ->
                    Icon(CairnIcons.Sparkles, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "$subtitle ($count items)",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            CairnSecondaryButton(
                onClick = onInstall,
                isActive = true,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text("Add Pack", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun BlueprintCatalogRow(
    blueprint: LifeAtlasBlueprint,
    installed: Boolean,
    onInstall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val bpCat = lifeRealmCategoryKey(blueprint.realm.id)
    val bpPal = style.categoryPalette(bpCat)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.controlCorner),
        color = if (installed) bpPal.soft.copy(alpha = 0.55f) else style.surface,
        border = BorderStroke(1.dp, if (installed) bpPal.main else bpPal.border.copy(alpha = 0.65f)),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIconTile(category = bpCat, size = CategoryTileSize.SM) { tint ->
                    Icon(
                        imageVector = iconForLifeRealm(blueprint.realm),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = blueprint.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = style.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${blueprint.realm.shortLabel} · ${blueprint.trackerType.label} · ${blueprint.cadence.label}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = bpPal.ink.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (blueprint.note.isNotBlank()) {
                        Text(
                            text = blueprint.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            if (installed) {
                CairnTagBadge(
                    text = "Tracked",
                    tint = bpPal.ink,
                    background = bpPal.soft,
                    border = bpPal.border
                )
            } else {
                CairnSecondaryButton(
                    onClick = onInstall,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("+ Track", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private fun quickActionLabelFor(snap: LifeAtlasItemSnapshot): String = when (snap.trackerType) {
    LifeTrackerType.COUNTER, LifeTrackerType.BUDGET_CAP -> "+${LifeAtlasEngine.formatNumber(snap.item.step)}"
    LifeTrackerType.MASTERY -> "+${LifeAtlasEngine.formatNumber(snap.item.step)}%"
    LifeTrackerType.CHECKLIST, LifeTrackerType.CADENCE_DUE -> "Done"
    LifeTrackerType.METRIC -> "Log"
    LifeTrackerType.COLLECTION -> "+ Entry"
}

fun iconForLifeRealm(realm: LifeRealm): ImageVector = when (realm) {
    LifeRealm.BODY_VITALS -> CairnIcons.Activity
    LifeRealm.MONEY_ASSETS -> CairnIcons.Coins
    LifeRealm.HOME_MAINTENANCE -> CairnIcons.Wrench
    LifeRealm.DOCS_ADMIN -> CairnIcons.FileText
    LifeRealm.PEOPLE_FAMILY -> CairnIcons.HeartHandshake
    LifeRealm.WORK_CRAFT -> CairnIcons.Hammer
    LifeRealm.SKILLS_MASTERY -> CairnIcons.Target
    LifeRealm.KNOWLEDGE_IDEAS -> CairnIcons.Brain
    LifeRealm.GEAR_INVENTORY -> CairnIcons.FolderOpen
    LifeRealm.FOOD_NUTRITION -> CairnIcons.Utensils
    LifeRealm.MEDIA_CULTURE -> CairnIcons.Sparkles
    LifeRealm.MIND_STILLNESS -> CairnIcons.Sprout
}

// === COMPOSE PREVIEW GALLERY (Ready for IDE Previews & HotSwan CI Catalog) ===

private fun sampleAtlasPreviewState(): AppState {
    val today = "2026-12-17"
    val now = 1_797_500_000_000L
    val items = listOf(
        LifeAtlasEngine.createItem(
            id = "prev_1",
            title = "Emergency Fund Runway",
            realm = LifeRealm.MONEY_ASSETS,
            trackerType = LifeTrackerType.METRIC,
            cadence = LifeCadence.MONTHLY,
            unit = "months",
            targetValue = 6.0,
            priority = LifePriority.ESSENTIAL,
            pinned = true,
            todayStr = today,
            nowMs = now
        ).copy(currentValue = 4.5, lastLoggedDate = today),
        LifeAtlasEngine.createItem(
            id = "prev_2",
            title = "Hydration",
            realm = LifeRealm.BODY_VITALS,
            trackerType = LifeTrackerType.COUNTER,
            cadence = LifeCadence.DAILY,
            unit = "glasses",
            targetValue = 8.0,
            priority = LifePriority.ESSENTIAL,
            pinned = true,
            todayStr = today,
            nowMs = now
        ).copy(currentValue = 5.0, lastLoggedDate = today),
        LifeAtlasEngine.createItem(
            id = "prev_3",
            title = "HVAC Air Filter Swap",
            realm = LifeRealm.HOME_MAINTENANCE,
            trackerType = LifeTrackerType.CADENCE_DUE,
            cadence = LifeCadence.QUARTERLY,
            cadenceDays = 90,
            todayStr = "2026-09-01",
            nowMs = now
        ).copy(nextDueDate = "2026-12-10"),
        LifeAtlasEngine.createItem(
            id = "prev_4",
            title = "Spanish Immersion",
            realm = LifeRealm.SKILLS_MASTERY,
            trackerType = LifeTrackerType.MASTERY,
            cadence = LifeCadence.DAILY,
            unit = "%",
            step = 5.0,
            targetValue = 100.0,
            todayStr = today,
            nowMs = now
        ).copy(masteryPercent = 62, currentValue = 62.0)
    )
    val logs = listOf(
        LifeAtlasEntry("l1", "prev_1", "2026-10-17", now - 5_000_000_000L, 3.2, 0.4),
        LifeAtlasEntry("l2", "prev_1", "2026-11-17", now - 2_500_000_000L, 3.9, 0.7),
        LifeAtlasEntry("l3", "prev_1", today, now, 4.5, 0.6),
        LifeAtlasEntry("l4", "prev_2", today, now, 5.0, 5.0)
    )
    return AppState(lifeAtlasItems = items, lifeAtlasLogs = logs)
}

@Composable
private fun LifeAtlasPreviewHost(
    isDarkMode: Boolean,
    state: AppState
) {
    SelfCareHeroNativeTheme(isDarkMode = isDarkMode) {
        LifeAtlasContent(
            summary = LifeAtlasEngine.buildSummary(state, "2026-12-17"),
            catalogMatches = LifeAtlasEngine.searchCatalog("", null, state.lifeAtlasItems.orEmpty()),
            activeSurface = "ledger",
            selectedRealm = null,
            selectedView = LifeAtlasViewFilter.ALL,
            searchQuery = "",
            lowEnergyOnly = false,
            onSurfaceChange = {},
            onSelectRealm = {},
            onSelectView = {},
            onSearchQueryChange = {},
            onOpenCreate = {},
            onOpenWorkspace = {},
            onQuickLog = {},
            onInstallBlueprint = {},
            onInstallStarterPack = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Life Atlas — Light Phone", showBackground = true, widthDp = 390)
@Composable
private fun LifeAtlasLightPhonePreview() {
    LifeAtlasPreviewHost(isDarkMode = false, state = sampleAtlasPreviewState())
}

@Preview(name = "Life Atlas — Dark Phone", showBackground = true, widthDp = 390)
@Composable
private fun LifeAtlasDarkPhonePreview() {
    LifeAtlasPreviewHost(isDarkMode = true, state = sampleAtlasPreviewState())
}

@Preview(name = "Life Atlas — Tablet 2-Col", showBackground = true, widthDp = 820)
@Composable
private fun LifeAtlasTabletPreview() {
    LifeAtlasPreviewHost(isDarkMode = false, state = sampleAtlasPreviewState())
}

@Preview(name = "Life Atlas — Empty Starter", showBackground = true, widthDp = 390)
@Composable
private fun LifeAtlasEmptyPreview() {
    LifeAtlasPreviewHost(isDarkMode = false, state = AppState())
}
