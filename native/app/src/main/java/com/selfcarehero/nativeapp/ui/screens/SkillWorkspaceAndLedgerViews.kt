package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.PillarLedgerGroup
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.SkillFreshnessState
import com.selfcarehero.nativeapp.domain.SkillLedgerEntry
import com.selfcarehero.nativeapp.domain.SkillMasteryLedgerState
import com.selfcarehero.nativeapp.domain.SubSkillLedgerEntry
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOk
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Option B — "Mastery Ledger" view for the redesigned Skill & Mind Map studio.
 * Clean Tree | Map switcher, Active Skill Focus ember spotlight, collapsible Pillar -> Skill -> Sub-Skill
 * hierarchy with auto-rollup mastery bars, staleness/recall badges, inline micro-drill logging, and whole-app sync cues.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillMasteryLedgerView(
    ledger: SkillMasteryLedgerState,
    rootPillars: List<NodeItem>,
    pillarFilter: String,
    searchQuery: String,
    undoCount: Int,
    onSelectSurfaceMode: (String) -> Unit,
    onPillarFilterChange: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onUndo: () -> Unit,
    onOpenWorkspace: (String) -> Unit,
    onPracticeNow: (nodeId: String, title: String, minutes: Int) -> Unit,
    onScheduleSkill: (String) -> Unit,
    onOpenQuickLog: (nodeId: String) -> Unit,
    onOpenQuickAdd: (defaultParentId: String?) -> Unit,
    onCreateRootPillar: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val calmAmber = if (style.isDark) InkEmberDarkWarn else CairnStatusWarn
    val calmPass = if (style.isDark) InkEmberDarkOk else CairnStatusPass
    var collapsedPillarIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header: Skills & Mind Map + Tree | Map switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val staleSuffix = if (ledger.staleOrDueCount > 0) " · ${ledger.staleOrDueCount} due" else ""
            Box(modifier = Modifier.weight(1f)) {
                CairnSectionTitle(
                    title = "Skills & Mind Map",
                    subtitle = "${ledger.totalActiveSkills} active skills · ${ledger.totalSubSkills} sub-skills$staleSuffix",
                    categoryKey = "learning",
                    icon = CairnIcons.Brain
                )
            }
            Spacer(Modifier.width(8.dp))
            SkillSurfaceModeToggle(
                activeMode = "ledger",
                onSelectMode = onSelectSurfaceMode
            )
        }

        // Compact utility strip: search + pillar filter + undo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(style.controlCorner),
                color = if (showSearchBar || searchQuery.isNotBlank()) style.emberSoft else style.surfaceSunken,
                border = BorderStroke(1.dp, if (showSearchBar || searchQuery.isNotBlank()) style.ember else style.line),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.controlCorner))
                    .clickable { showSearchBar = !showSearchBar }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(CairnIcons.Search, contentDescription = "Filter skills", tint = style.text2, modifier = Modifier.size(15.dp))
                    Text("Filter", style = MaterialTheme.typography.labelMedium, color = style.text2)
                }
            }

            if (undoCount > 0) {
                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = style.surfaceSunken,
                    border = BorderStroke(1.dp, style.line),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .clickable { onUndo() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(CairnIcons.Undo2, contentDescription = null, tint = style.text2, modifier = Modifier.size(14.dp))
                        Text("Undo ($undoCount)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = "+ Pillar",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = style.emberText,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable { onCreateRootPillar() }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            )
        }

        if (showSearchBar || searchQuery.isNotBlank()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search skills, sub-skills, or notes") },
                singleLine = true,
                shape = RoundedCornerShape(style.controlCorner),
                modifier = Modifier.fillMaxWidth()
            )
        }

        val pillarCategoryKeys = remember { listOf("learning", "deep-work", "health", "rest", "relationships", "systems", "joy") }
        if (rootPillars.size > 1) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CairnSelectChip(
                    label = "All",
                    selected = pillarFilter == "all",
                    onClick = { onPillarFilterChange("all") },
                    categoryKey = "systems",
                    isEmberHighlight = true
                )
                rootPillars.forEachIndexed { idx, p ->
                    CairnSelectChip(
                        label = p.n,
                        selected = pillarFilter == p.id,
                        onClick = { onPillarFilterChange(if (pillarFilter == p.id) "all" else p.id) },
                        categoryKey = pillarCategoryKeys[idx % pillarCategoryKeys.size],
                        isEmberHighlight = true
                    )
                }
            }
        }

        // 2. Active Skill Focus warm-ember spotlight card
        val focus = ledger.activeFocus
        if (focus != null) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.emberSoft,
                border = BorderStroke(1.dp, style.ember.copy(alpha = 0.42f)),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(style.cardCorner))
                    .clickable { onOpenWorkspace(focus.workspaceSkillId) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = CairnIcons.Flame,
                                contentDescription = null,
                                tint = style.ember,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Active Skill Focus",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                        }
                        if (ledger.lowEnergyMode) {
                            Text(
                                text = "Low-energy fit",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = focus.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = style.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = focus.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Text(
                            text = focus.drillPrompt,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CairnPrimaryButton(
                            onClick = { onPracticeNow(focus.targetNodeId, focus.title, focus.suggestedMinutes) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Practice Now", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        }
                        CairnSecondaryButton(
                            onClick = { onScheduleSkill(focus.targetNodeId) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Schedule", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 3. Collapsible Pillar -> Skill -> Sub-Skill Ledger Groups
        if (ledger.pillars.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "No skills match \"$searchQuery\"" else "Start your Skill Ledger",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "Organize pillars, skills, and sub-skills synchronized with your Time Blocks, Habits, Roadmap, and Recall.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    CairnPrimaryButton(
                        onClick = {
                            if (searchQuery.isNotBlank()) {
                                onSearchQueryChange("")
                            } else {
                                onCreateRootPillar()
                            }
                        }
                    ) {
                        Text(if (searchQuery.isNotBlank()) "Clear search" else "Create first pillar")
                    }
                }
            }
        } else {
            ledger.pillars.forEach { group ->
                val isCollapsed = group.pillar.id in collapsedPillarIds
                PillarLedgerSectionCard(
                    group = group,
                    isCollapsed = isCollapsed,
                    calmAmber = calmAmber,
                    calmPass = calmPass,
                    onToggleCollapse = {
                        collapsedPillarIds = if (isCollapsed) {
                            collapsedPillarIds - group.pillar.id
                        } else {
                            collapsedPillarIds + group.pillar.id
                        }
                    },
                    onOpenWorkspace = onOpenWorkspace,
                    onOpenQuickLog = onOpenQuickLog,
                    onAddSkillUnderPillar = { onOpenQuickAdd(group.pillar.id) }
                )
            }
        }

        // 4. Full-width bottom "+ Add skill or sub-skill" button
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(style.cardCorner))
                .clickable { onOpenQuickAdd(pillarFilter.takeIf { it != "all" }) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Add skill or sub-skill",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = style.text
                )
            }
        }
    }
}

@Composable
private fun PillarLedgerSectionCard(
    group: PillarLedgerGroup,
    isCollapsed: Boolean,
    calmAmber: androidx.compose.ui.graphics.Color,
    calmPass: androidx.compose.ui.graphics.Color,
    onToggleCollapse: () -> Unit,
    onOpenWorkspace: (String) -> Unit,
    onOpenQuickLog: (String) -> Unit,
    onAddSkillUnderPillar: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Section header: color-coded pillar tile + skill count + avg mastery
        val pCat = when {
            group.pillar.n.contains("learn", ignoreCase = true) || group.pillar.n.contains("mind", ignoreCase = true) -> "learning"
            group.pillar.n.contains("body", ignoreCase = true) || group.pillar.n.contains("health", ignoreCase = true) -> "health"
            group.pillar.n.contains("care", ignoreCase = true) || group.pillar.n.contains("rel", ignoreCase = true) -> "relationships"
            group.pillar.n.contains("rest", ignoreCase = true) || group.pillar.n.contains("calm", ignoreCase = true) -> "rest"
            group.pillar.n.contains("build", ignoreCase = true) || group.pillar.n.contains("work", ignoreCase = true) -> "deep-work"
            else -> "systems"
        }
        val pPal = style.categoryPalette(pCat)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(style.smallCorner))
                .clickable { onToggleCollapse() }
                .padding(horizontal = 2.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                CategoryIconTile(category = pCat, size = CategoryTileSize.SM) { tint ->
                    Icon(
                        imageVector = CairnIcons.forEmojiOrKey(group.pillar.e),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = group.pillar.n,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = pPal.ink
                )
                val skillWord = if (group.skills.size == 1) "skill" else "skills"
                Text(
                    text = "· ${group.skills.size} $skillWord · ${group.averageMasteryPercent}% avg",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text3
                )
            }
            Icon(
                imageVector = if (isCollapsed) CairnIcons.ChevronRight else CairnIcons.ChevronDown,
                contentDescription = if (isCollapsed) "Expand ${group.pillar.n}" else "Collapse ${group.pillar.n}",
                tint = pPal.main,
                modifier = Modifier.size(18.dp)
            )
        }

        HorizontalDivider(color = pPal.border, thickness = 1.dp)

        if (!isCollapsed) {
            if (group.skills.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(style.cardCorner),
                    color = style.surfaceSunken,
                    border = BorderStroke(1.dp, style.line),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(style.cardCorner))
                        .clickable { onAddSkillUnderPillar() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "No skills in ${group.pillar.n} yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text3
                        )
                        Text(
                            text = "+ Add skill",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.emberText
                        )
                    }
                }
            } else {
                group.skills.forEach { skill ->
                    SkillLedgerCard(
                        skill = skill,
                        calmAmber = calmAmber,
                        calmPass = calmPass,
                        onOpenWorkspace = { onOpenWorkspace(skill.node.id) },
                        onOpenQuickLog = onOpenQuickLog
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillLedgerCard(
    skill: SkillLedgerEntry,
    calmAmber: androidx.compose.ui.graphics.Color,
    calmPass: androidx.compose.ui.graphics.Color,
    onOpenWorkspace: () -> Unit,
    onOpenQuickLog: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val isAttention = skill.freshness in setOf(
        SkillFreshnessState.DUE_RECALL,
        SkillFreshnessState.NEEDS_REVIEW,
        SkillFreshnessState.STALE
    )

    Surface(
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surface,
        border = BorderStroke(1.dp, if (isAttention) calmAmber.copy(alpha = 0.35f) else style.line),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.cardCorner))
            .clickable { onOpenWorkspace() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top row: Skill Name + Mastery ratio + Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = skill.node.n,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (skill.isAutoRolledUp) {
                            Text(
                                text = "AUTO",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text3
                            )
                        }
                    }
                    Text(
                        text = "${skill.sync.compactSummaryLine()} · ${skill.practiceHoursLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${skill.effectiveMastery}/10",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = if (skill.effectiveMastery >= 8) calmPass else style.emberText
                    )
                    Icon(
                        imageVector = CairnIcons.ChevronRight,
                        contentDescription = "Open ${skill.node.n} workspace",
                        tint = style.text3,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Slim ember mastery bar
            SkillMasteryProgressBar(
                progress = skill.masteryPercent / 100f,
                accentColor = if (skill.effectiveMastery >= 9) calmPass else style.ember
            )

            // Indented Sub-Skills tree rail
            if (skill.subSkills.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    skill.subSkills.forEach { sub ->
                        SubSkillLedgerRailRow(
                            sub = sub,
                            calmAmber = calmAmber,
                            calmPass = calmPass,
                            onQuickLog = { onOpenQuickLog(sub.node.id) },
                            onOpenParentWorkspace = onOpenWorkspace
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubSkillLedgerRailRow(
    sub: SubSkillLedgerEntry,
    calmAmber: androidx.compose.ui.graphics.Color,
    calmPass: androidx.compose.ui.graphics.Color,
    onQuickLog: () -> Unit,
    onOpenParentWorkspace: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val statusColor = when (sub.freshness) {
        SkillFreshnessState.MASTERED -> calmPass
        SkillFreshnessState.DUE_RECALL,
        SkillFreshnessState.NEEDS_REVIEW,
        SkillFreshnessState.STALE -> calmAmber
        else -> style.text2
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(style.smallCorner))
            .clickable { onOpenParentWorkspace() }
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tree guide rail
        Box(
            modifier = Modifier
                .width(16.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .fillMaxHeight()
                    .background(style.lineStrong)
            )
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .height(1.5.dp)
                    .background(style.lineStrong)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = sub.node.n,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "${sub.effectiveMastery}/10",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text2
                )
                Text(
                    text = "· ${sub.statusLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        if (sub.isCompletedToday) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = style.okSoft,
                tonalElevation = 0.dp
            ) {
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelSmall,
                    color = calmPass,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = style.surfaceSunken,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onQuickLog() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, tint = style.emberText, modifier = Modifier.size(13.dp))
                    Text(
                        text = "Log",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }
            }
        }
    }
}

/**
 * Option D — "Skill Workspace" detail view.
 * Circular mastery ring, Start Focus / Log Practice / Feynman Recall actions, Sub-skills breakdown,
 * 2x2 Synchronized Across Cairn cards, and Prerequisites & Links.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillWorkspaceView(
    skill: SkillLedgerEntry,
    onBack: () -> Unit,
    onOpenEditSkill: () -> Unit,
    onOpenInMap: () -> Unit,
    onStartFocus: (nodeId: String, title: String, minutes: Int) -> Unit,
    onOpenLogPractice: (nodeId: String) -> Unit,
    onOpenFeynmanRecall: () -> Unit,
    onAddSubSkill: () -> Unit,
    onEditSubSkill: (String) -> Unit,
    onScheduleTimeBlock: () -> Unit,
    onOpenTimeBlocking: () -> Unit,
    onLogOrCreateHabit: () -> Unit,
    onOpenLinkGoalDialog: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenLinkPrerequisite: () -> Unit,
    onNavigateToRelatedSkill: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val calmAmber = if (style.isDark) InkEmberDarkWarn else CairnStatusWarn
    val calmPass = if (style.isDark) InkEmberDarkOk else CairnStatusPass

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Bar: Back + Pillar / Skill Breadcrumb + Map + Edit
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable { onBack() }
                    .padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = CairnIcons.ChevronLeft,
                    contentDescription = "Back to Skill Ledger",
                    tint = style.text,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${skill.pillarName} / ${skill.node.n}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = style.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(style.smallCorner),
                    color = style.surfaceSunken,
                    border = BorderStroke(1.dp, style.line),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .clickable { onOpenInMap() }
                ) {
                    Text(
                        text = "Map",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.text2,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                    )
                }
                IconButton(
                    onClick = onOpenEditSkill,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(CairnIcons.Edit3, contentDescription = "Edit skill", tint = style.text2, modifier = Modifier.size(18.dp))
                }
            }
        }

        // 2. Hero Card with Circular Ember Mastery Ring + 3 Action Buttons
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = skill.node.n,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "${skill.stageLabel} · ${skill.masteryPercent}% mastery",
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.emberText,
                            fontWeight = FontWeight.Medium
                        )
                        val rollupHint = if (skill.isAutoRolledUp) {
                            "Auto-rolled from ${skill.subSkills.size} sub-skills"
                        } else {
                            "Manual mastery"
                        }
                        Text(
                            text = "${skill.practiceHoursLabel} logged · ${skill.lastPracticedLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text2
                        )
                        Text(
                            text = rollupHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    SkillMasteryRing(
                        percent = skill.masteryPercent,
                        accentColor = if (skill.effectiveMastery >= 9) calmPass else style.ember
                    )
                }

                // 3-Button Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val focusMins = (skill.node.microDrillMinutes ?: 25).coerceIn(10, 90)
                    CairnPrimaryButton(
                        onClick = { onStartFocus(skill.node.id, skill.node.n, focusMins) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text("Start Focus", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    CairnSecondaryButton(
                        onClick = { onOpenLogPractice(skill.node.id) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text("Log Practice", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    CairnSecondaryButton(
                        onClick = onOpenFeynmanRecall,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (skill.sync.dueRecallCount > 0) "Recall (${skill.sync.dueRecallCount})" else "Recall",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 3. Section 1 — Sub-skills breakdown
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sub-skills (${skill.subSkills.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = if (skill.isAutoRolledUp) "Rolls up to parent" else "Add to auto-roll mastery",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text3
                )
            }

            if (skill.subSkills.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(style.cardCorner),
                    color = style.surfaceSunken,
                    border = BorderStroke(1.dp, style.line),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Break '${skill.node.n}' into 2–4 sub-skills to track micro-drills, staleness alerts, and automatic mastery rollup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                skill.subSkills.forEach { sub ->
                    WorkspaceSubSkillCard(
                        sub = sub,
                        calmAmber = calmAmber,
                        calmPass = calmPass,
                        onLogPractice = { onOpenLogPractice(sub.node.id) },
                        onEdit = { onEditSubSkill(sub.node.id) }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(style.cardCorner))
                    .clickable { onAddSubSkill() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, tint = style.text2, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add sub-skill", style = MaterialTheme.typography.labelLarge, color = style.text)
                }
            }
        }

        // 4. Section 2 — Synchronized Across Cairn (2x2 Grid)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Synchronized Across Cairn",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SyncOverviewTile(
                    icon = CairnIcons.Calendar,
                    title = "Time Blocks",
                    detail = skill.sync.nextTimeBlockLabel,
                    actionLabel = if (skill.sync.upcomingTimeBlock != null) "Open Plan" else "Schedule",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (skill.sync.upcomingTimeBlock != null) onOpenTimeBlocking() else onScheduleTimeBlock()
                    }
                )
                SyncOverviewTile(
                    icon = CairnIcons.Flame,
                    title = "Daily Habit",
                    detail = skill.sync.primaryHabitTitle?.let { title ->
                        if (skill.sync.primaryHabitStreakDays > 0) "$title · ${skill.sync.primaryHabitStreakDays}d streak" else title
                    } ?: "No habit linked",
                    actionLabel = if (skill.sync.primaryHabitTitle != null) "Log today" else "Add habit",
                    modifier = Modifier.weight(1f),
                    onClick = onLogOrCreateHabit
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SyncOverviewTile(
                    icon = CairnIcons.Target,
                    title = "Roadmap Goal",
                    detail = skill.sync.primaryGoalTitle?.let { "$it · ${skill.sync.primaryGoalProgressLabel}" }
                        ?: "Not linked to a goal",
                    actionLabel = if (skill.sync.primaryGoalTitle != null) "Open / Change" else "Link goal",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLinkGoalDialog
                )
                SyncOverviewTile(
                    icon = CairnIcons.BookOpen,
                    title = "Library & Journal",
                    detail = "${skill.sync.linkedBooks.size + skill.sync.linkedVideos.size} resources · ${skill.sync.linkedJournalEntries.size} notes",
                    actionLabel = if (skill.sync.linkedBooks.isNotEmpty() || skill.sync.linkedVideos.isNotEmpty()) "Library" else "Reflect",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (skill.sync.linkedBooks.isNotEmpty() || skill.sync.linkedVideos.isNotEmpty()) {
                            onOpenLibrary()
                        } else {
                            onOpenJournal()
                        }
                    }
                )
            }
        }

        // 5. Section 3 — Prerequisites & Links
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.line),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Prerequisites & Links",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "+ Link skill",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.emberText,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.smallCorner))
                            .clickable { onOpenLinkPrerequisite() }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    )
                }

                if (skill.sync.prerequisites.isEmpty() && skill.sync.unlocks.isEmpty()) {
                    Text(
                        text = "Connect prerequisites or downstream skills to build your knowledge dependency graph.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text3
                    )
                } else {
                    if (skill.sync.prerequisites.isNotEmpty()) {
                        Text("Builds on", style = MaterialTheme.typography.labelSmall, color = style.text3)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            skill.sync.prerequisites.forEach { rel ->
                                CairnSelectChip(
                                    label = "← ${rel.title}",
                                    selected = false,
                                    onClick = { onNavigateToRelatedSkill(rel.nodeId) }
                                )
                            }
                        }
                    }
                    if (skill.sync.unlocks.isNotEmpty()) {
                        Text("Unlocks", style = MaterialTheme.typography.labelSmall, color = style.text3)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            skill.sync.unlocks.forEach { rel ->
                                CairnSelectChip(
                                    label = "→ ${rel.title}",
                                    selected = false,
                                    onClick = { onNavigateToRelatedSkill(rel.nodeId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceSubSkillCard(
    sub: SubSkillLedgerEntry,
    calmAmber: androidx.compose.ui.graphics.Color,
    calmPass: androidx.compose.ui.graphics.Color,
    onLogPractice: () -> Unit,
    onEdit: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val badgeColor = when (sub.freshness) {
        SkillFreshnessState.MASTERED -> calmPass
        SkillFreshnessState.DUE_RECALL,
        SkillFreshnessState.NEEDS_REVIEW,
        SkillFreshnessState.STALE -> calmAmber
        else -> style.text2
    }

    Surface(
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.cardCorner))
            .clickable { onEdit() }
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = sub.node.n,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "${sub.statusLabel} · ${sub.practiceHoursLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${sub.effectiveMastery}/10",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = style.emberSoft,
                        border = BorderStroke(1.dp, style.ember.copy(alpha = 0.45f)),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLogPractice() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(CairnIcons.Plus, contentDescription = null, tint = style.emberText, modifier = Modifier.size(13.dp))
                            Text("Log", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.emberText)
                        }
                    }
                }
            }

            SkillMasteryProgressBar(
                progress = sub.masteryPercent / 100f,
                accentColor = if (sub.effectiveMastery >= 9) calmPass else style.ember
            )

            Text(
                text = "Micro-drill: ${sub.microDrillPrompt}",
                style = MaterialTheme.typography.labelSmall,
                color = style.text3,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SyncOverviewTile(
    icon: ImageVector,
    title: String,
    detail: String,
    actionLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp,
        modifier = modifier
            .heightIn(min = 104.dp)
            .clip(RoundedCornerShape(style.cardCorner))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = style.ember, modifier = Modifier.size(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.emberText
            )
        }
    }
}

@Composable
fun SkillSurfaceModeToggle(
    activeMode: String,
    onSelectMode: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = style.surfaceSunken,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf("ledger" to "Tree", "map" to "Map").forEach { (id, label) ->
                val isSelected = activeMode == id
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = if (isSelected) style.surfaceRaised else style.surfaceSunken,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onSelectMode(id) }
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) style.text else style.text2
                        )
                        if (isSelected) {
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(2.dp)
                                    .background(style.ember, RoundedCornerShape(1.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillMasteryProgressBar(
    progress: Float,
    accentColor: androidx.compose.ui.graphics.Color
) {
    val style = LocalSanctuaryStyle.current
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(style.surfaceSunken)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentColor)
            )
        }
    }
}

@Composable
private fun SkillMasteryRing(
    percent: Int,
    accentColor: androidx.compose.ui.graphics.Color
) {
    val style = LocalSanctuaryStyle.current
    val clamped = percent.coerceIn(0, 100)
    val trackColor = style.lineStrong
    Box(
        modifier = Modifier
            .size(72.dp)
            .semantics {
                contentDescription = "Skill mastery $clamped percent"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(72.dp)) {
            val strokePx = 6.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * (clamped / 100f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$clamped%",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = CairnMonoFamily),
            fontWeight = FontWeight.Bold,
            color = style.text
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickLogSkillPracticeDialog(
    node: NodeItem,
    onDismiss: () -> Unit,
    onLog: (minutes: Int, note: String?) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var minutes by rememberSaveable(node.id) { mutableIntStateOf((node.microDrillMinutes ?: 15).coerceIn(5, 90)) }
    var note by rememberSaveable(node.id) { mutableStateOf("") }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Log Practice · ${node.n}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                if (!node.microDrillPrompt.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.surfaceSunken,
                        border = BorderStroke(1.dp, style.line),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Micro-drill: ${node.microDrillPrompt}",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Text("Duration", style = MaterialTheme.typography.labelMedium, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 15, 25, 45, 60).forEach { m ->
                        CairnSelectChip(
                            label = "${m}m",
                            selected = minutes == m,
                            onClick = { minutes = m },
                            isEmberHighlight = true
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("What did you practice? (optional)") },
                    shape = RoundedCornerShape(style.controlCorner),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                    CairnPrimaryButton(
                        onClick = {
                            onLog(minutes, note.trim().takeIf { it.isNotBlank() })
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Log ${minutes}m", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddSkillOrSubSkillDialog(
    allNodes: List<NodeItem>,
    initialParentId: String?,
    onDismiss: () -> Unit,
    onCreate: (
        parentId: String,
        title: String,
        nature: String,
        importance: String,
        microDrillPrompt: String?,
        microDrillMinutes: Int?
    ) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val activeNodes = remember(allNodes) { allNodes.filter { it.isArchived != true } }
    val rootPillars = remember(activeNodes) { activeNodes.filter { it.p == "0" } }
    val skills = remember(activeNodes, rootPillars) {
        val rootIds = rootPillars.map { it.id }.toSet()
        activeNodes.filter { it.p in rootIds }
    }
    val parentCandidates = remember(rootPillars, skills) { rootPillars + skills }

    var selectedParentId by rememberSaveable(initialParentId) {
        mutableStateOf(
            initialParentId?.takeIf { id -> parentCandidates.any { it.id == id } }
                ?: parentCandidates.firstOrNull()?.id
                ?: "0"
        )
    }
    var title by rememberSaveable { mutableStateOf("") }
    var nature by rememberSaveable { mutableStateOf("skill") }
    var importance by rememberSaveable { mutableStateOf("medium") }
    var drillPrompt by rememberSaveable { mutableStateOf("") }
    var drillMinutes by rememberSaveable { mutableIntStateOf(15) }
    var titleError by rememberSaveable { mutableStateOf<String?>(null) }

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
                    text = "Add Skill or Sub-Skill",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = null
                    },
                    label = { Text("Skill or sub-skill name") },
                    isError = titleError != null,
                    singleLine = true,
                    shape = RoundedCornerShape(style.controlCorner),
                    modifier = Modifier.fillMaxWidth()
                )
                titleError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                }

                if (parentCandidates.isNotEmpty()) {
                    Text("Place under", style = MaterialTheme.typography.labelMedium, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        parentCandidates.take(12).forEach { cand ->
                            val prefix = if (cand.p == "0") "Pillar: " else ""
                            CairnSelectChip(
                                label = "$prefix${cand.n}",
                                selected = selectedParentId == cand.id,
                                onClick = { selectedParentId = cand.id },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                Text("Type", style = MaterialTheme.typography.labelMedium, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("skill" to "Skill", "technique" to "Sub-skill", "habit" to "Habit", "concept" to "Concept").forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = nature == id,
                            onClick = { nature = id },
                            isEmberHighlight = true
                        )
                    }
                }

                OutlinedTextField(
                    value = drillPrompt,
                    onValueChange = { drillPrompt = it },
                    label = { Text("Micro-drill prompt (optional)") },
                    placeholder = { Text("e.g. Sketch 1 cache invalidation flow") },
                    shape = RoundedCornerShape(style.controlCorner),
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 15, 20, 30).forEach { m ->
                        CairnSelectChip(
                            label = "${m}m drill",
                            selected = drillMinutes == m,
                            onClick = { drillMinutes = m }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                    CairnPrimaryButton(
                        onClick = {
                            if (title.trim().isEmpty()) {
                                titleError = "Enter a skill name"
                                return@CairnPrimaryButton
                            }
                            onCreate(
                                selectedParentId,
                                title.trim(),
                                nature,
                                importance,
                                drillPrompt.trim().takeIf { it.isNotBlank() },
                                drillMinutes
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Add", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun LinkSkillRoadmapGoalDialog(
    skillTitle: String,
    currentGoalId: String?,
    goals: List<RoadmapGoal>,
    onDismiss: () -> Unit,
    onSelectGoal: (String?) -> Unit,
    onOpenRoadmap: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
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
                    text = "Link Roadmap Goal · $skillTitle",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )

                if (goals.isEmpty()) {
                    Text(
                        text = "No roadmap goals created yet. Create a goal in Roadmap and link it back here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                } else {
                    goals.take(15).forEach { goal ->
                        val isLinked = goal.id == currentGoalId
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = if (isLinked) style.emberSoft else style.surfaceSunken,
                            border = BorderStroke(1.dp, if (isLinked) style.ember else style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable {
                                    onSelectGoal(if (isLinked) null else goal.id)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    Text(
                                        text = goal.status.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2
                                    )
                                }
                                if (isLinked) {
                                    Icon(CairnIcons.Check, contentDescription = "Linked", tint = style.ember, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = {
                            onDismiss()
                            onOpenRoadmap()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open Roadmap", style = MaterialTheme.typography.labelLarge)
                    }
                    CairnPrimaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Done", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
