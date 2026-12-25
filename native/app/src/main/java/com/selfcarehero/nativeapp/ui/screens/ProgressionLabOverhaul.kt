package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.TargetMilestone
import com.selfcarehero.nativeapp.ui.*
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.resolveTagChipColors
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role

private fun labDomainCategoryKey(domain: String): String = when (domain.trim().lowercase()) {
    "fitness" -> "health"
    "reading" -> "learning"
    "digital" -> "rest"
    "impact" -> "relationships"
    "growth" -> "joy"
    "roadmap" -> "deep-work"
    else -> "systems"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProgressionLabOverhaulSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val today = remember { DateTimeUtils.todayStr() }
    val selectedTab by viewModel.selectedLabTab.collectAsState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf("active") }
    var categoryFilter by rememberSaveable { mutableStateOf("all") }
    var activityDomainFilter by rememberSaveable { mutableStateOf("all") }

    var editingTarget by remember { mutableStateOf<Pair<Boolean, MeasurableTarget?>?>(null) }
    var logProgressTarget by remember { mutableStateOf<MeasurableTarget?>(null) }
    var scheduleTargetItem by remember { mutableStateOf<MeasurableTarget?>(null) }
    var confirmDeleteTargetId by remember { mutableStateOf<String?>(null) }
    var readingBookToLog by remember { mutableStateOf<BookResourceItem?>(null) }

    val tagsById = remember(appState.roadmapTags) { appState.roadmapTags.associateBy { it.id } }
    val skillsById = remember(appState.nodes) { appState.nodes.associateBy { it.id } }
    val roadmapById = remember(appState.roadmapGoals) { appState.roadmapGoals.associateBy { it.id } }

    val activeTargetsCount = remember(appState.measurableTargets) {
        appState.measurableTargets.count { it.status == "active" }
    }
    val reachedTargetsCount = remember(appState.measurableTargets) {
        appState.measurableTargets.count { CrossHubSynergyEngine.computeTargetStatus(it).isReached }
    }
    val reductionTargets = remember(appState.measurableTargets) {
        appState.measurableTargets.filter { CrossHubSynergyEngine.computeTargetStatus(it).isReduction }
    }
    val underCeilingCount = remember(reductionTargets) {
        reductionTargets.count { CrossHubSynergyEngine.computeTargetStatus(it).isUnderCeiling }
    }
    val todaysLogsCount = remember(appState.activityRecords, today) {
        appState.activityRecords.count { it.date == today }
    }

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        // Header + 4 Pastel KPIs + Quick Actions + Color-Coded Tab Strip
        CairnCard(borderColor = style.categoryPalette("deep-work").border) {
            CairnSectionTitle(
                title = "Progression Lab",
                subtitle = "Measurable targets, reduction ceilings, workouts, reading, and impact",
                categoryKey = "deep-work",
                icon = CairnIcons.Target
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                CairnPrimaryButton(
                    onClick = { editingTarget = true to null },
                    modifier = Modifier.weight(1f)
                ) { Text("+ New Target", maxLines = 1) }
                CairnSecondaryButton(
                    onClick = {
                        val firstActive = appState.measurableTargets.firstOrNull { it.status == "active" }
                            ?: appState.measurableTargets.firstOrNull()
                        if (firstActive != null) {
                            logProgressTarget = firstActive
                        } else {
                            editingTarget = true to null
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("+ Log Activity", maxLines = 1) }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnStatPill(
                    label = "Active Targets",
                    value = "$activeTargetsCount / ${appState.measurableTargets.size}",
                    categoryKey = "deep-work",
                    icon = CairnIcons.Target,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Targets Reached",
                    value = "$reachedTargetsCount",
                    categoryKey = "health",
                    icon = CairnIcons.CheckCircle2,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnStatPill(
                    label = "Under Ceiling",
                    value = "$underCeilingCount / ${reductionTargets.size}",
                    categoryKey = "rest",
                    icon = CairnIcons.ShieldCheck,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Today's Logs",
                    value = "$todaysLogsCount",
                    categoryKey = "joy",
                    icon = CairnIcons.Flame,
                    modifier = Modifier.weight(1f)
                )
            }

            CairnDomainTabStrip(
                items = listOf(
                    CairnDomainTabItem("targets", "Targets", "deep-work", CairnIcons.Target, appState.measurableTargets.size),
                    CairnDomainTabItem("workouts", "Workouts", "health", CairnIcons.Dumbbell),
                    CairnDomainTabItem("reading", "Reading", "learning", CairnIcons.BookOpen),
                    CairnDomainTabItem("digital", "Digital", "rest", CairnIcons.Smartphone),
                    CairnDomainTabItem("impact", "Impact", "relationships", CairnIcons.HeartHandshake),
                    CairnDomainTabItem("log", "Activity Log", "systems", CairnIcons.Activity, appState.activityRecords.size.takeIf { it > 0 }),
                    CairnDomainTabItem("analytics", "Analytics", "joy", CairnIcons.BarChart3)
                ),
                selectedValue = selectedTab,
                onSelect = { viewModel.selectLabTab(it) }
            )
        }

        when (selectedTab) {
            "workouts" -> CalisthenicsWorkoutHubSection(appState = appState, viewModel = viewModel)
            "digital" -> DigitalWellbeingFullHubSection(appState = appState, viewModel = viewModel, onNavigate = onNavigate)
            "impact" -> ImpactAndRelationshipsFullHubSection(appState = appState, viewModel = viewModel, onNavigate = onNavigate)
            "reading" -> {
                val readPal = style.categoryPalette("learning")
                CairnCard(borderColor = readPal.border) {
                    CairnSectionTitle(
                        title = "Reading Progress & Sync",
                        subtitle = "Logging pages automatically updates reading Targets, curves, and XP",
                        categoryKey = "learning",
                        icon = CairnIcons.BookOpen,
                        trailingActionLabel = "Full Library",
                        onTrailingAction = { viewModel.selectGrowthHub(GrowthHub.LIBRARY) }
                    )

                    if (appState.bookResources.isEmpty()) {
                        Text(
                            text = "No books in your Library yet. Open Full Library to add your current read.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        appState.bookResources.forEachIndexed { idx, book ->
                            val pct = LibraryResourceEngine.calcReadingPercent(book.pagesRead, book.totalPages, book.chapters)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryIconTile(category = "learning", size = CategoryTileSize.SM) { tint ->
                                            Icon(CairnIcons.BookOpen, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(book.title, fontWeight = FontWeight.SemiBold, color = style.text)
                                            Text(
                                                text = "${book.author} · ${book.pagesRead}/${book.totalPages}p ($pct%)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = CairnMonoFamily,
                                                color = style.text2
                                            )
                                        }
                                    }
                                    CairnPrimaryButton(
                                        onClick = { readingBookToLog = book },
                                        containerColor = readPal.main,
                                        contentColor = style.onEmber,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) { Text("Log Pages", fontSize = 11.sp) }
                                }
                                CairnProgressTrack(
                                    progress = (pct / 100f).coerceIn(0f, 1f),
                                    indicatorColor = readPal.main,
                                    trackColor = readPal.soft,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (idx < appState.bookResources.lastIndex) {
                                    HorizontalDivider(color = style.line, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
            "log" -> {
                CairnCard {
                    CairnSectionTitle(
                        title = "Activity Log Feed",
                        subtitle = "Recent cross-hub sessions with XP and notes",
                        categoryKey = "systems",
                        icon = CairnIcons.Activity
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all", "fitness", "reading", "digital", "impact", "growth", "roadmap").forEach { dom ->
                            CairnSelectChip(
                                label = dom.replaceFirstChar { it.uppercase() },
                                selected = activityDomainFilter == dom,
                                onClick = { activityDomainFilter = dom },
                                categoryKey = labDomainCategoryKey(dom),
                                isEmberHighlight = true
                            )
                        }
                    }
                    val filteredLogs = appState.activityRecords.filter {
                        activityDomainFilter == "all" || it.domain.equals(activityDomainFilter, ignoreCase = true)
                    }
                    if (filteredLogs.isEmpty()) {
                        Text(
                            text = "No activity logs match this domain yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        filteredLogs.take(25).forEachIndexed { idx, act ->
                            val actCat = labDomainCategoryKey(act.domain)
                            val actPal = style.categoryPalette(actCat)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryIconTile(category = actCat, size = CategoryTileSize.SM) { tint ->
                                            Icon(CairnIcons.Activity, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(act.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text)
                                                CairnTagBadge(
                                                    text = act.domain,
                                                    tint = actPal.ink,
                                                    background = actPal.soft,
                                                    border = actPal.border
                                                )
                                            }
                                            Text(
                                                text = "${act.date} · ${act.value.roundToInt()} ${act.unit}${(act.xpEarned ?: 0).takeIf { it > 0 }?.let { " · +$it XP" } ?: ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = CairnMonoFamily,
                                                color = style.text2
                                            )
                                            if (!act.notes.isNullOrBlank()) {
                                                Text(act.notes, style = MaterialTheme.typography.labelSmall, color = style.text)
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteActivityRecord(act.id) },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Trash2, contentDescription = "Delete activity ${act.title}", tint = style.danger, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < filteredLogs.take(25).lastIndex) {
                                    HorizontalDivider(color = style.line)
                                }
                            }
                        }
                    }
                }
            }
            "analytics" -> {
                CairnCard(borderColor = style.categoryPalette("joy").border) {
                    CairnSectionTitle(
                        title = "Progression Analytics",
                        subtitle = "Milestones, reduction ceilings & domain momentum",
                        categoryKey = "joy",
                        icon = CairnIcons.BarChart3
                    )
                    val totalMs = appState.measurableTargets.sumOf { it.milestones.size }
                    val doneMs = appState.measurableTargets.sumOf { t -> t.milestones.count { it.isCompleted } }
                    val ceilingPct = if (reductionTargets.isEmpty()) 100
                    else ((underCeilingCount.toDouble() / reductionTargets.size) * 100.0).roundToInt()

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnStatPill(
                            label = "Milestones Done",
                            value = "$doneMs / $totalMs",
                            categoryKey = "deep-work",
                            icon = CairnIcons.CheckCircle2,
                            modifier = Modifier.weight(1f)
                        )
                        CairnStatPill(
                            label = "Ceiling Compliance",
                            value = "$ceilingPct%",
                            categoryKey = "health",
                            icon = CairnIcons.ShieldCheck,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val byDomain = appState.activityRecords.groupBy { it.domain.ifBlank { "growth" } }
                        .mapValues { (_, list) -> list.size }
                        .entries.sortedByDescending { it.value }
                    val maxLogs = max(1, byDomain.maxOfOrNull { it.value } ?: 1)

                    CairnSectionTitle(
                        title = "Logs by Domain",
                        categoryKey = "systems",
                        icon = CairnIcons.TrendingUp
                    )
                    if (byDomain.isEmpty()) {
                        Text("Log activities across hubs to see domain momentum here.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    } else {
                        byDomain.forEach { (dom, count) ->
                            val ratio = (count.toFloat() / maxLogs).coerceIn(0f, 1f)
                            val domPal = style.categoryPalette(labDomainCategoryKey(dom))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(dom.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = domPal.ink)
                                    Text("$count logs", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.text2)
                                }
                                CairnProgressTrack(
                                    progress = ratio,
                                    indicatorColor = domPal.main,
                                    trackColor = domPal.soft,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                // TARGETS TAB
                CairnCard {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search targets, units, notes...") },
                        leadingIcon = { Icon(CairnIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all", "active", "paused", "completed").forEach { st ->
                            CairnSelectChip(
                                label = st.replaceFirstChar { it.uppercase() },
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                                categoryKey = when (st) {
                                    "active" -> "deep-work"
                                    "completed" -> "health"
                                    "paused" -> "rest"
                                    else -> "systems"
                                },
                                isEmberHighlight = true
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all", "fitness", "reading", "digital", "impact", "growth").forEach { cat ->
                            CairnSelectChip(
                                label = cat.replaceFirstChar { it.uppercase() },
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = cat },
                                categoryKey = labDomainCategoryKey(cat),
                                isEmberHighlight = false
                            )
                        }
                    }

                    CairnSectionTitle(
                        title = "Quick Presets",
                        categoryKey = "joy",
                        icon = CairnIcons.Sparkles
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "daily_reading" to "+ Daily Reading",
                            "screen_ceiling" to "+ Screen Ceiling",
                            "pushup_volume" to "+ Weekly Strength",
                            "daily_kindness" to "+ Daily Kindness"
                        ).forEach { (presetKey, label) ->
                            CairnSecondaryButton(
                                onClick = { viewModel.applyTargetPreset(presetKey) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text(label, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }

                val filteredTargets = remember(appState.measurableTargets, searchQuery, statusFilter, categoryFilter) {
                    val q = searchQuery.trim().lowercase()
                    appState.measurableTargets.filter { t ->
                        val matchesStatus = statusFilter == "all" || t.status.equals(statusFilter, ignoreCase = true)
                        val matchesCat = categoryFilter == "all" || t.category.equals(categoryFilter, ignoreCase = true)
                        val matchesQ = q.isEmpty() ||
                            t.title.lowercase().contains(q) ||
                            t.description.lowercase().contains(q) ||
                            t.unit.lowercase().contains(q)
                        matchesStatus && matchesCat && matchesQ
                    }
                }

                if (filteredTargets.isEmpty()) {
                    CairnCard {
                        Text(
                            text = "No targets match this filter. Tap + New Target or pick a Quick Preset above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                } else {
                    filteredTargets.forEach { t ->
                        val eval = remember(t) { CrossHubSynergyEngine.computeTargetStatus(t) }
                        val ringPath = remember(t.id) { Path() }
                        val ringColor = when {
                            eval.isReduction && !eval.isUnderCeiling -> style.danger
                            eval.isReached -> style.ok
                            else -> style.ember
                        }
                        val trackColor = style.lineStrong
                        val linkedSkill = t.linkedSkillId?.let { skillsById[it] }
                        val linkedRoadmap = t.linkedRoadmapGoalId?.let { roadmapById[it] }

                        CairnCard {
                            // Top Row: 56dp Circular Progress Ring + Title + Metadata + Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(56.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .semantics {
                                                contentDescription = "${t.title} progress ring: ${eval.pct} percent"
                                            }
                                    ) {
                                        ringPath.reset()
                                        drawArc(
                                            color = trackColor,
                                            startAngle = -90f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = ringColor,
                                            startAngle = -90f,
                                            sweepAngle = 360f * eval.ratio,
                                            useCenter = false,
                                            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                    Icon(
                                        imageVector = CairnIcons.forEmojiOrKey(t.icon),
                                        contentDescription = null,
                                        tint = style.emberText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = t.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${t.category.replaceFirstChar { it.uppercase() }} · ${t.trackingPeriod.replaceFirstChar { it.uppercase() }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2
                                        )
                                        if (linkedSkill != null) {
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(style.smallCorner))
                                                    .clickable { viewModel.selectGrowthHub(GrowthHub.DOMAINS) }
                                                    .padding(horizontal = 6.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = "Skill: ${linkedSkill.n}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = style.ok
                                                )
                                            }
                                        }
                                        if (linkedRoadmap != null) {
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(style.smallCorner))
                                                    .clickable { viewModel.selectGrowthHub(GrowthHub.ROADMAP) }
                                                    .padding(horizontal = 6.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = "Roadmap Link",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = style.emberText
                                                )
                                            }
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { editingTarget = false to t },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(CairnIcons.Edit3, contentDescription = "Edit ${t.title}", tint = style.text2, modifier = Modifier.size(18.dp))
                                }
                            }

                            // Sunken Progress Box matching Screenshot 1
                            CairnSunkenBox {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${t.currentProgress.roundToInt()} / ${t.targetValue.roundToInt()} ${t.unit}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    Text(
                                        text = if (eval.isReduction) {
                                            if (eval.isUnderCeiling) "Under Ceiling" else "Over Ceiling"
                                        } else "${eval.pct}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            eval.isReduction && !eval.isUnderCeiling -> style.danger
                                            eval.isReached || eval.isUnderCeiling -> style.ok
                                            else -> style.emberText
                                        }
                                    )
                                }
                                CairnProgressTrack(
                                    progress = eval.ratio,
                                    height = 7.dp,
                                    indicatorColor = ringColor,
                                    trackColor = style.lineStrong,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Milestones Checklist
                            if (t.milestones.isNotEmpty()) {
                                val msDone = t.milestones.count { it.isCompleted }
                                Text(
                                    text = "MILESTONES ($msDone/${t.milestones.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text2
                                )
                                t.milestones.forEachIndexed { idx, ms ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(style.smallCorner))
                                            .toggleable(value = ms.isCompleted, role = Role.Checkbox, onValueChange = { viewModel.toggleTargetMilestone(t.id, ms.id) }),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = ms.isCompleted,
                                            onCheckedChange = null,
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = style.primary,
                                                checkmarkColor = style.onPrimary,
                                                uncheckedColor = style.text2
                                            )
                                        )
                                        Text(
                                            text = "#${idx + 1} ${ms.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (ms.isCompleted) style.text2 else style.text,
                                            textDecoration = if (ms.isCompleted) TextDecoration.LineThrough else null,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // Tags
                            if (t.tagIds.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    t.tagIds.forEach { tid ->
                                        val tag = tagsById[tid]
                                        if (tag != null) {
                                            val (bg, fg) = resolveTagChipColors(tag.color, style.surfaceSunken, style.text2)
                                            CairnTagBadge(text = tag.name, background = bg, tint = fg, border = bg)
                                        }
                                    }
                                }
                            }

                            // Status & Actions Footer
                            HorizontalDivider(color = style.line)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CairnSecondaryButton(
                                    onClick = { scheduleTargetItem = t },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Schedule", style = MaterialTheme.typography.labelSmall)
                                }
                                CairnSecondaryButton(
                                    onClick = {
                                        val nextStatus = if (t.status == "paused") "active" else "paused"
                                        viewModel.toggleMeasurableTargetStatus(t.id, nextStatus)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(if (t.status == "paused") "Resume" else "Pause", style = MaterialTheme.typography.labelSmall)
                                }
                                if (confirmDeleteTargetId == t.id) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.deleteMeasurableTarget(t.id)
                                            confirmDeleteTargetId = null
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) { Text("Confirm Delete", color = style.danger, style = MaterialTheme.typography.labelSmall) }
                                } else {
                                    IconButton(
                                        onClick = { confirmDeleteTargetId = t.id },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Trash2, contentDescription = "Delete ${t.title}", tint = style.danger, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Base: ${t.baselineValue.roundToInt()} ${t.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                                CairnSecondaryButton(
                                    onClick = { logProgressTarget = t },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Log Session", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingTarget?.let { (isNew, initial) ->
        TargetEditorDialog(
            isNew = isNew,
            initial = initial,
            appState = appState,
            today = today,
            onDismiss = { editingTarget = null },
            onSave = { updated ->
                viewModel.saveMeasurableTarget(updated)
                editingTarget = null
            }
        )
    }

    logProgressTarget?.let { t ->
        var deltaStr by remember { mutableStateOf("1") }
        var note by remember { mutableStateOf("") }
        var deltaError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { logProgressTarget = null }) {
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
                        text = "Log Session: ${t.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = deltaStr,
                        onValueChange = {
                            deltaStr = it
                            if (deltaError != null) deltaError = null
                        },
                        label = { Text("Amount (${t.unit})") },
                        isError = deltaError != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    deltaError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1", "5", "10", "20", "30").forEach { quick ->
                            CairnSelectChip(
                                label = "+$quick",
                                selected = deltaStr == quick,
                                onClick = { deltaStr = quick; deltaError = null },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Session note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { logProgressTarget = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val delta = deltaStr.toDoubleOrNull()
                                if (delta == null || delta <= 0.0) {
                                    deltaError = "Enter a positive number."
                                } else {
                                    viewModel.logMeasurableTargetProgress(t.id, delta, note.trim().takeIf { it.isNotBlank() })
                                    logProgressTarget = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    scheduleTargetItem?.let { t ->
        ScheduleEntityBlockDialog(
            title = t.title,
            defaultDate = today,
            defaultTime = t.reminderTime ?: "09:00",
            defaultDurationMinutes = 30,
            onDismiss = { scheduleTargetItem = null },
            onConfirm = { date, time, dur, withReminder ->
                viewModel.scheduleEntityTimeBlockAndReminder(
                    title = t.title,
                    category = t.category,
                    dateStr = date,
                    startTime = time,
                    durationMinutes = dur,
                    linkedEntityType = "target",
                    linkedEntityId = t.id,
                    createReminder = withReminder
                )
                scheduleTargetItem = null
            }
        )
    }

    readingBookToLog?.let { bk ->
        var pagesReadStr by remember { mutableStateOf("15") }
        var minsStr by remember { mutableStateOf("25") }
        var quote by remember { mutableStateOf("") }
        var formError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { readingBookToLog = null }) {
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
                        text = "Log Reading: ${bk.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pagesReadStr,
                            onValueChange = {
                                pagesReadStr = it.filter(Char::isDigit)
                                if (formError != null) formError = null
                            },
                            label = { Text("Pages Read") },
                            isError = formError != null,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minsStr,
                            onValueChange = {
                                minsStr = it.filter(Char::isDigit)
                                if (formError != null) formError = null
                            },
                            label = { Text("Minutes") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    formError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(
                        value = quote,
                        onValueChange = { quote = it },
                        label = { Text("Quote or takeaway (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = { readingBookToLog = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val pages = pagesReadStr.toIntOrNull() ?: 0
                                val mins = minsStr.toIntOrNull() ?: 0
                                if (pages <= 0 || mins <= 0) {
                                    formError = "Enter pages and minutes greater than 0."
                                } else {
                                    viewModel.logBookReadingSession(bk.id, pages, mins, quote.trim().takeIf { it.isNotBlank() })
                                    readingBookToLog = null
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetEditorDialog(
    isNew: Boolean,
    initial: MeasurableTarget?,
    appState: AppState,
    today: String,
    onDismiss: () -> Unit,
    onSave: (MeasurableTarget) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var icon by remember { mutableStateOf(initial?.icon ?: "🎯") }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "fitness") }
    var type by remember { mutableStateOf(initial?.type ?: "quantity") }
    var baselineStr by remember { mutableStateOf((initial?.baselineValue ?: 0.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }) }
    var goalStr by remember { mutableStateOf((initial?.targetValue ?: 30.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }) }
    var unit by remember { mutableStateOf(initial?.unit ?: "reps") }
    var isReduction by remember { mutableStateOf(initial?.isReductionTarget == true || initial?.type == "reduction") }
    var trackingPeriod by remember { mutableStateOf(initial?.trackingPeriod ?: "daily") }
    var startDate by remember { mutableStateOf(initial?.startDate?.ifBlank { today } ?: today) }
    var targetDate by remember { mutableStateOf(initial?.targetDate ?: "") }
    var linkedSkillId by remember { mutableStateOf(initial?.linkedSkillId) }
    var linkedRoadmapGoalId by remember { mutableStateOf(initial?.linkedRoadmapGoalId) }
    var selectedTagIds by remember { mutableStateOf(initial?.tagIds.orEmpty().toSet()) }
    var milestones by remember { mutableStateOf(initial?.milestones.orEmpty()) }
    var draftMilestoneTitle by remember { mutableStateOf("") }
    var draftMilestoneTarget by remember { mutableStateOf("") }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled == true) }
    var reminderTime by remember { mutableStateOf(initial?.reminderTime ?: "09:00") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var goalError by remember { mutableStateOf<String?>(null) }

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
                    .heightIn(max = 580.dp)
                    .imePadding()
            ) {
                Text(
                    text = if (isNew) "New Progression Target" else "Edit Progression Target",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier
                        .padding(top = 18.dp, start = 18.dp, end = 18.dp, bottom = 8.dp)
                        .semantics { heading() }
                )
                HorizontalDivider(color = style.line)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                Text("Icon", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("🎯", "💪", "📖", "📱", "🌱", "🧠", "⏱️", "🔥").forEach { ic ->
                        CairnSelectChip(label = ic, selected = icon == ic, onClick = { icon = ic }, isEmberHighlight = true)
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null) titleError = null
                    },
                    label = { Text("Target Title *") },
                    isError = titleError != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                titleError?.let { err ->
                    Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description & Purpose") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("fitness", "reading", "digital", "impact", "growth").forEach { cat ->
                        CairnSelectChip(
                            label = cat.replaceFirstChar { it.uppercase() },
                            selected = category == cat,
                            onClick = { category = cat },
                            isEmberHighlight = true
                        )
                    }
                }

                Text("Target type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("quantity", "duration", "frequency", "reduction", "milestone", "consistency").forEach { tp ->
                        CairnSelectChip(
                            label = tp.replaceFirstChar { it.uppercase() },
                            selected = type == tp,
                            onClick = {
                                type = tp
                                if (tp == "reduction") isReduction = true
                            },
                            isEmberHighlight = true
                        )
                    }
                }

                // Measurement Parameters Box matching Screenshot 3
                CairnSunkenBox {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Measurement Parameters",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        CairnTagBadge(
                            text = if (isReduction) "Reduction Ceiling" else "Accumulation Target",
                            isEmber = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = baselineStr,
                            onValueChange = { baselineStr = it },
                            label = { Text("Baseline") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = goalStr,
                            onValueChange = {
                                goalStr = it
                                if (goalError != null) goalError = null
                            },
                            label = { Text("Target Goal *") },
                            isError = goalError != null,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    goalError?.let { err ->
                        Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = isReduction, role = Role.Checkbox, onValueChange = { isReduction = it }),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isReduction,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(checkedColor = style.ember)
                        )
                        Text(
                            text = "Treat as reduction ceiling (staying below target value wins)",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                    }
                }

                Text("Tracking period", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("daily", "weekly", "monthly", "once", "custom").forEach { pd ->
                        CairnSelectChip(
                            label = pd.replaceFirstChar { it.uppercase() },
                            selected = trackingPeriod == pd,
                            onClick = { trackingPeriod = pd },
                            isEmberHighlight = true
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Start Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetDate,
                        onValueChange = { targetDate = it },
                        label = { Text("Target Date (opt)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                val skills = appState.nodes.filter { it.p != "0" && it.isArchived != true }
                if (skills.isNotEmpty()) {
                    Text("Link to skill node", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(label = "None", selected = linkedSkillId == null, onClick = { linkedSkillId = null })
                        skills.take(8).forEach { sk ->
                            CairnSelectChip(
                                label = sk.n,
                                selected = linkedSkillId == sk.id,
                                onClick = { linkedSkillId = sk.id },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                if (appState.roadmapGoals.isNotEmpty()) {
                    Text("Link to roadmap goal", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(label = "None", selected = linkedRoadmapGoalId == null, onClick = { linkedRoadmapGoalId = null })
                        appState.roadmapGoals.take(6).forEach { rg ->
                            CairnSelectChip(
                                label = rg.title,
                                selected = linkedRoadmapGoalId == rg.id,
                                onClick = { linkedRoadmapGoalId = rg.id },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                if (appState.roadmapTags.isNotEmpty()) {
                    Text("Tags", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        appState.roadmapTags.forEach { tag ->
                            CairnSelectChip(
                                label = "#${tag.name}",
                                selected = tag.id in selectedTagIds,
                                onClick = {
                                    selectedTagIds = if (tag.id in selectedTagIds) selectedTagIds - tag.id else selectedTagIds + tag.id
                                },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                CairnSunkenBox {
                    Text("Milestones builder", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = draftMilestoneTitle,
                            onValueChange = { draftMilestoneTitle = it },
                            label = { Text("Milestone title") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = draftMilestoneTarget,
                            onValueChange = { draftMilestoneTarget = it },
                            label = { Text("At val") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                        CairnSecondaryButton(
                            onClick = {
                                if (draftMilestoneTitle.isNotBlank()) {
                                    milestones = milestones + TargetMilestone(
                                        id = DateTimeUtils.nextUniqueId("ms"),
                                        title = draftMilestoneTitle.trim(),
                                        targetValue = draftMilestoneTarget.toDoubleOrNull()
                                    )
                                    draftMilestoneTitle = ""
                                    draftMilestoneTarget = ""
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) { Text("+ Add") }
                    }
                    milestones.forEach { ms ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• ${ms.title}${ms.targetValue?.let { " (@ ${it.roundToInt()})" } ?: ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { milestones = milestones.filterNot { it.id == ms.id } },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(CairnIcons.Trash2, contentDescription = "Remove ${ms.title}", tint = style.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily Practice Reminder", style = MaterialTheme.typography.bodyMedium, color = style.text)
                    CairnSwitch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it }, contentDescriptionLabel = "Daily Practice Reminder")
                }
                if (reminderEnabled) {
                    OutlinedTextField(
                        value = reminderTime,
                        onValueChange = { reminderTime = it },
                        label = { Text("Reminder Time (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                }

                HorizontalDivider(color = style.line)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            val parsedGoal = goalStr.toDoubleOrNull()
                            when {
                                title.isBlank() -> titleError = "Enter a target title."
                                parsedGoal == null || parsedGoal <= 0.0 -> goalError = "Target goal must be greater than 0."
                                else -> {
                                    val now = System.currentTimeMillis()
                                    val saved = (initial ?: MeasurableTarget(
                                        id = DateTimeUtils.nextUniqueId("tgt", now),
                                        createdAt = now
                                    )).copy(
                                        title = title.trim(),
                                        description = description.trim(),
                                        category = category,
                                        icon = icon,
                                        type = type,
                                        unit = unit.trim().ifBlank { "units" },
                                        baselineValue = baselineStr.toDoubleOrNull() ?: 0.0,
                                        targetValue = parsedGoal,
                                        isReductionTarget = isReduction,
                                        trackingPeriod = trackingPeriod,
                                        startDate = startDate.trim().ifBlank { today },
                                        targetDate = targetDate.trim().takeIf { it.isNotBlank() },
                                        linkedSkillId = linkedSkillId,
                                        linkedRoadmapGoalId = linkedRoadmapGoalId,
                                        tagIds = selectedTagIds.toList(),
                                        milestones = milestones,
                                        reminderEnabled = reminderEnabled,
                                        reminderTime = reminderTime.trim().takeIf { reminderEnabled && it.isNotBlank() },
                                        notes = notes.trim(),
                                        updatedAt = now
                                    )
                                    onSave(saved)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(if (isNew) "Create Target" else "Save Changes") }
                }
            }
        }
    }
}
