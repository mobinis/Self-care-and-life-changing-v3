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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.VirtueEngine
import com.selfcarehero.nativeapp.domain.VirtueIconKey
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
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

    Column(verticalArrangement = Arrangement.spacedBy(style.listSpacing)) {
        SanctuarySectionCard(title = "FRANKLIN 13-VIRTUE LEDGER ($markedCount/13 TODAY)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = CairnIcons.Scale,
                    contentDescription = null,
                    tint = style.emberText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Week ${focus.cycleWeek}/13 (Cycle ${focus.quarterCycle}/4) · ${matrix.adherencePct}% 7-day adherence",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text2,
                    modifier = Modifier.weight(1f)
                )
            }

            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = iconForVirtue(focus.virtue.iconKey),
                        contentDescription = null,
                        tint = style.emberText,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WEEK ${focus.cycleWeek} FOCUS: ${focus.virtue.name.uppercase()}",
                            style = CairnSectionKicker,
                            color = style.emberText
                        )
                        Text(
                            text = focus.virtue.motto,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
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
                    color = style.emberText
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "daily" to "Daily Examination",
                    "matrix" to "7-Day Matrix (${matrix.totalMarks}/${matrix.possibleMarks})"
                ).forEach { (id, label) ->
                    val active = viewMode == id
                    CairnSelectChip(
                        label = label,
                        selected = active,
                        onClick = { viewMode = id },
                        isEmberHighlight = true,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Tab
                                selected = active
                            }
                    )
                }
            }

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
                        color = if (isOn) style.emberSoft else style.surfaceSunken,
                        border = BorderStroke(
                            1.dp,
                            when {
                                isOn -> style.ember.copy(alpha = 0.65f)
                                isFocus -> style.ember.copy(alpha = 0.35f)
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
                            Icon(
                                imageVector = iconForVirtue(v.iconKey),
                                contentDescription = null,
                                tint = if (isOn || isFocus) style.emberText else style.text2,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${v.order.toString().padStart(2, '0')}. ${v.name}${if (isFocus) " · Focus" else ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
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
                                    tint = style.emberText,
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
                    CairnSunkenBox(
                        borderColor = if (row.isFocusVirtue) style.ember.copy(alpha = 0.45f) else style.line
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { viewModel.toggleVirtue(row.virtue.key) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = iconForVirtue(row.virtue.iconKey),
                                    contentDescription = null,
                                    tint = if (row.isFocusVirtue) style.emberText else style.text2,
                                    modifier = Modifier.size(16.dp)
                                )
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
                                color = if (row.dayMarks.lastOrNull() == true) style.emberText else style.text2
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = style.line)
            Text(
                text = "EVENING SELF-EXAMINATION (WHAT GOOD HAVE I DONE TODAY?)",
                style = CairnSectionKicker,
                color = style.text2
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
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Evening Examination (+15 XP)")
            }
        }
    }
}
