package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.VirtueEngine
import com.selfcarehero.nativeapp.domain.VirtueIconKey
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSubTabBar
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

internal fun iconForVirtue(key: VirtueIconKey): ImageVector = when (key) {
    VirtueIconKey.UTENSILS -> CairnIcons.Utensils
    VirtueIconKey.VOLUME_X -> CairnIcons.VolumeX
    VirtueIconKey.LAYOUT_GRID -> CairnIcons.LayoutGrid
    VirtueIconKey.TARGET -> CairnIcons.Target
    VirtueIconKey.COINS -> CairnIcons.Coins
    VirtueIconKey.HAMMER -> CairnIcons.Hammer
    VirtueIconKey.SHIELD_CHECK -> CairnIcons.ShieldCheck
    VirtueIconKey.SCALE -> CairnIcons.Scale
    VirtueIconKey.GAUGE -> CairnIcons.Gauge
    VirtueIconKey.SPARKLES -> CairnIcons.Sparkles
    VirtueIconKey.WAVES -> CairnIcons.Waves
    VirtueIconKey.HEART_HANDSHAKE -> CairnIcons.HeartHandshake
    VirtueIconKey.COMPASS -> CairnIcons.Compass
}

// === HUB 12: FRANKLIN VIRTUES (SHARED ACROSS GROWTH & REFLECT) ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FranklinVirtuesHubSection(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    val records = appState.virtueRecords.orEmpty()
    val todayRecord = remember(records, today) { records.firstOrNull { it.date == today } }
    val todayVirtues = todayRecord?.virtues.orEmpty()
    val markedCount = todayVirtues.values.count { it }
    val matrix = remember(records, today) { VirtueEngine.buildFranklinWeeklyMatrix(records, today) }
    val focus = matrix.focusVirtue
    var viewMode by rememberSaveable { mutableStateOf("daily") }
    var reflectionText by rememberSaveable(todayRecord?.eveningReflection) {
        mutableStateOf(todayRecord?.eveningReflection ?: "")
    }

    val relPal = style.categoryPalette("relationships")
    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        SanctuarySectionCard(
            title = "Franklin 13-Virtue Ledger ($markedCount/13 Today)",
            categoryKey = "relationships",
            icon = CairnIcons.Scale
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnStatPill(
                    label = "Week Focus",
                    value = "${focus.cycleWeek}/13",
                    categoryKey = "relationships",
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "7d Adherence",
                    value = "${matrix.adherencePct}%",
                    categoryKey = "systems",
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Cycle",
                    value = "${focus.quarterCycle}/4",
                    categoryKey = "joy",
                    modifier = Modifier.weight(1f)
                )
            }

            CairnCard(
                color = relPal.soft.copy(alpha = 0.55f),
                borderColor = relPal.border
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryIconTile(category = "relationships", size = CategoryTileSize.MD) { tint ->
                        Icon(
                            imageVector = iconForVirtue(focus.virtue.iconKey),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Week ${focus.cycleWeek} Focus: ${focus.virtue.name}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = style.displayFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = relPal.ink
                        )
                        Text(
                            text = focus.virtue.motto,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = style.text
                        )
                    }
                }
                Text(
                    text = "Golden Mean: ${focus.virtue.goldenMean}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text
                )
                Text(
                    text = "Why & Science: ${focus.virtue.psychologicalMechanism}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Text(
                    text = "If-Then Cue: ${focus.virtue.implementationCue}",
                    style = MaterialTheme.typography.labelSmall,
                    color = relPal.ink
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.openJournalWithLink(
                                JournalEntityLink("virtue", focus.virtue.key, focus.virtue.name),
                                JournalEntryType.EVENING_WIND_DOWN.id
                            )
                            onNavigate(SanctuaryRoute.REFLECT)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Reflect in Journal", style = MaterialTheme.typography.labelSmall) }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.addLearnedItem(
                                title = "Virtue: ${focus.virtue.name}",
                                takeaway = "${focus.virtue.motto} — ${focus.virtue.implementationCue}",
                                pillarId = "mind",
                                category = "Character",
                                prompt = "How does ${focus.virtue.name} avoid both excess and deficiency?",
                                answer = focus.virtue.goldenMean
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Save Principle", style = MaterialTheme.typography.labelSmall) }
                }
            }

            CairnSubTabBar(
                items = listOf(
                    CairnDomainTabItem("daily", "Daily Examination", "relationships", CairnIcons.Check),
                    CairnDomainTabItem("matrix", "7-Day Matrix (${matrix.totalMarks}/${matrix.possibleMarks})", "systems", CairnIcons.BarChart3)
                ),
                selectedValue = viewMode,
                onSelect = { viewMode = it }
            )

            if (viewMode == "daily") {
                VirtueEngine.FRANKLIN_VIRTUES.forEach { v ->
                    val isOn = todayVirtues[v.key] == true
                    val isFocus = v.key == focus.virtue.key
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable { viewModel.toggleVirtue(v.key) },
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (isOn) relPal.soft else style.surface,
                        border = BorderStroke(
                            if (isOn) 1.5.dp else 1.dp,
                            when {
                                isOn -> relPal.main
                                isFocus -> relPal.border
                                else -> style.line
                            }
                        ),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CategoryIconTile(
                                category = if (isOn || isFocus) "relationships" else "systems",
                                size = CategoryTileSize.SM
                            ) { tint ->
                                Icon(
                                    imageVector = iconForVirtue(v.iconKey),
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${v.order.toString().padStart(2, '0')}. ${v.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    if (isFocus) {
                                        CairnTagBadge(
                                            text = "Focus",
                                            tint = relPal.ink,
                                            background = relPal.soft,
                                            border = relPal.border
                                        )
                                    }
                                }
                                Text(
                                    text = v.motto,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                            if (isOn) {
                                Icon(
                                    CairnIcons.Check,
                                    contentDescription = "Practiced",
                                    tint = relPal.main,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = buildString {
                        append("7-Day Matrix (${matrix.totalMarks}/${matrix.possibleMarks} · ${matrix.adherencePct}%)")
                        matrix.strongestVirtueKey?.let { append(" · Strongest: ${VirtueEngine.findVirtue(it).name}") }
                        matrix.growthEdgeVirtueKey?.let { append(" · Growth edge: ${VirtueEngine.findVirtue(it).name}") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text2
                )
                matrix.rows.forEach { row ->
                    val practicedToday = row.dayMarks.lastOrNull() == true
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (practicedToday) relPal.soft else style.surface,
                        border = BorderStroke(
                            1.dp,
                            when {
                                practicedToday -> relPal.main
                                row.isFocusVirtue -> relPal.border
                                else -> style.line
                            }
                        ),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable { viewModel.toggleVirtue(row.virtue.key) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryIconTile(
                                    category = if (practicedToday || row.isFocusVirtue) "relationships" else "systems",
                                    size = CategoryTileSize.SM
                                ) { tint ->
                                    Icon(
                                        imageVector = iconForVirtue(row.virtue.iconKey),
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = row.virtue.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                            }
                            Text(
                                text = row.dayMarks.joinToString(" ") { if (it) "●" else "○" } + " (${row.daysUpheld}/7)",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = if (practicedToday) relPal.ink else style.text2
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = style.line)
            CairnSectionTitle(
                title = "Evening Self-Examination",
                subtitle = "What good have I done today?",
                categoryKey = "rest",
                icon = CairnIcons.Moon
            )
            OutlinedTextField(
                value = reflectionText,
                onValueChange = { reflectionText = it },
                label = { Text("Note one win or slip in today's virtue practice") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            CairnPrimaryButton(
                onClick = { viewModel.saveVirtueReflection(reflectionText) },
                containerColor = relPal.main,
                contentColor = style.onEmber,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Evening Examination (+15 XP)")
            }
        }
    }
}
