package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.plugins.FederatedPluginSearchHit
import com.selfcarehero.nativeapp.plugins.HostAppearanceSelection
import com.selfcarehero.nativeapp.plugins.HostCommandProposal
import com.selfcarehero.nativeapp.plugins.HostSlotContributionItem
import com.selfcarehero.nativeapp.plugins.PluginAppearanceAndMediaEngine
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginSlotBudgets
import com.selfcarehero.nativeapp.plugins.PluginThemePack
import com.selfcarehero.nativeapp.plugins.ResolvedMotionRuntime
import com.selfcarehero.nativeapp.plugins.ThemePackAuditReport
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IsolatedHostPluginSlotSection(
    slotId: String,
    items: List<HostSlotContributionItem>,
    pendingProposals: List<HostCommandProposal> = emptyList(),
    onResolveProposal: (proposalId: String, confirmed: Boolean) -> Unit = { _, _ -> },
    onStageSuggestion: (pluginId: String, displayName: String, caps: List<String>) -> Unit = { _, _, _ -> },
    onStageNavigate: (pluginId: String, displayName: String, caps: List<String>, targetRoute: String) -> Unit = { _, _, _, _ -> },
    onOpenPlugin: (pluginId: String) -> Unit,
    onDisablePlugin: (pluginId: String) -> Unit,
    onExecuteAction: (pluginId: String, nodeId: String, inputs: Map<String, String>, cancelled: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty() && pendingProposals.isEmpty()) return

    val style = LocalSanctuaryStyle.current
    val budget = PluginSlotBudgets.forSlot(slotId)

    CairnCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = CairnIcons.Puzzle,
                    contentDescription = null,
                    tint = style.emberText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${budget.title.uppercase()} (${items.size}/${budget.maxActivePlugins})",
                    style = CairnSectionKicker,
                    color = style.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }
            CairnTagBadge(text = "Redacted Slot · Isolated")
        }

        // Pending explicit confirmation proposals
        pendingProposals.forEach { prop ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = RoundedCornerShape(style.controlCorner),
                color = style.emberSoft,
                border = BorderStroke(1.dp, style.ember.copy(alpha = 0.45f)),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = CairnIcons.Sparkles,
                            contentDescription = null,
                            tint = style.emberText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Confirm Add-On Suggestion: ${prop.title}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    Text(
                        text = prop.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnPrimaryButton(
                            onClick = { onResolveProposal(prop.proposalId, true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Approve & Continue", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        CairnSecondaryButton(
                            onClick = { onResolveProposal(prop.proposalId, false) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(CairnIcons.X, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Decline", maxLines = 1)
                        }
                    }
                }
            }
        }

        items.forEach { item ->
            val rec = item.record
            val canSuggest = PluginCapability.PLUGIN_COMMAND_QUEUE_SUGGESTION.id in rec.approvedCapabilities
            val canNavHost = PluginCapability.PLUGIN_COMMAND_OPEN_HOST_ROUTE.id in rec.approvedCapabilities

            CairnSunkenBox(
                borderColor = if (item.renderResult.ok) style.line else style.danger.copy(alpha = 0.5f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = rec.displayName.ifBlank { rec.pluginId },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${rec.pluginId} · v${rec.activeVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CairnSecondaryButton(
                        onClick = { onOpenPlugin(rec.pluginId) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("Open", style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (canSuggest || canNavHost) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canSuggest) {
                            CairnSecondaryButton(
                                onClick = {
                                    onStageSuggestion(rec.pluginId, rec.displayName, rec.approvedCapabilities)
                                }
                            ) {
                                Text("Queue Draft", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (canNavHost) {
                            val targetRoute = if (slotId == "time_block.companion") "timeblocking" else "growth"
                            CairnSecondaryButton(
                                onClick = {
                                    onStageNavigate(rec.pluginId, rec.displayName, rec.approvedCapabilities, targetRoute)
                                }
                            ) {
                                Text("Go to Host", style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.width(4.dp))
                                Icon(CairnIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                item.errorNotice?.let { notice ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(style.smallCorner),
                        color = style.dangerSoft,
                        border = BorderStroke(1.dp, style.danger.copy(alpha = 0.4f)),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.labelSmall,
                                color = style.danger,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            CairnSecondaryButton(
                                onClick = { onDisablePlugin(rec.pluginId) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Disable", style = MaterialTheme.typography.labelSmall, color = style.danger)
                            }
                        }
                    }
                }

                if (item.renderResult.ok) {
                    PluginDeclarativeRenderer(
                        pluginId = rec.pluginId,
                        renderResult = item.renderResult,
                        compact = true,
                        onExecuteAction = { nodeId, inputs, cancelled ->
                            onExecuteAction(rec.pluginId, nodeId, inputs, cancelled)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FederatedPluginSearchSection(
    searchProviderCount: Int,
    query: String,
    hits: List<FederatedPluginSearchHit>,
    onQueryChange: (String) -> Unit,
    onOpenPlugin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (searchProviderCount <= 0) return

    val style = LocalSanctuaryStyle.current
    CairnCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = CairnIcons.Search,
                    contentDescription = null,
                    tint = style.emberText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "FEDERATED ADD-ON SEARCH ($searchProviderCount ACTIVE)",
                    style = CairnSectionKicker,
                    color = style.text2,
                    modifier = Modifier.semantics { heading() }
                )
            }
            CairnTagBadge(text = "Offline Only")
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("Search private add-on notes & check-ins offline...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (query.isNotBlank() && hits.isEmpty()) {
            Text(
                text = "No matching add-on records found locally.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
        }

        hits.forEach { hit ->
            CairnSunkenBox(
                modifier = Modifier
                    .clip(RoundedCornerShape(style.controlCorner))
                    .clickable { onOpenPlugin(hit.pluginId) },
                contentPadding = PaddingValues(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = hit.summary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${hit.pluginName} · ${hit.snippet}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = CairnIcons.ArrowRight,
                        contentDescription = "Open ${hit.pluginName}",
                        tint = style.text2,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceAndMediaStudioSection(
    selection: HostAppearanceSelection,
    activeThemePack: PluginThemePack,
    themeAudit: ThemePackAuditReport?,
    resolvedFontScale: Double,
    resolvedMotion: ResolvedMotionRuntime,
    ringtoneStatusMessage: String,
    onSelectThemePack: (String) -> Unit,
    onTestLowContrast: () -> Unit,
    onRestoreCrispInk: () -> Unit,
    onSelectFontPack: (String) -> Unit,
    onUpdateFontScale: (Double) -> Unit,
    onSelectMotionPack: (String) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onPreviewTone: (String) -> Unit,
    onAssignMindfulnessCue: (String) -> Unit,
    onSelectWatchDial: (String) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val rolledBack = themeAudit?.rolledBackToDefault == true

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(style.listSpacing)
    ) {
        // Header + Reset
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Appearance & Media Packs Studio (Tier 4)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "WCAG AA palette guard, local font scale (0.9x–2.0x), <=350ms reduced-motion presets, non-alarm bells, and watch dial previews.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                CairnSecondaryButton(onClick = onResetDefaults) {
                    Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset Safe", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // 1. Theme Packs & WCAG AA Contrast Guard
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(CairnIcons.Palette, contentDescription = null, tint = style.emberText, modifier = Modifier.size(16.dp))
                    Text(
                        text = "1. THEME PACKS & WCAG AA CONTRAST GUARD",
                        style = CairnSectionKicker,
                        color = style.text2
                    )
                }
                CairnTagBadge(
                    text = if (rolledBack) "AUTO-ROLLED BACK" else "WCAG AA VERIFIED",
                    isEmber = rolledBack,
                    tint = if (rolledBack) style.danger else style.ok
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS.forEach { pack ->
                    val active = activeThemePack.packId == pack.packId && !rolledBack
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button) { onSelectThemePack(pack.packId) }
                            .semantics {
                                role = Role.Button
                                selected = active
                            },
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (active) style.primary else style.surfaceSunken,
                        border = BorderStroke(1.dp, if (active) style.primary else style.line),
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = pack.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) style.onPrimary else style.text
                            )
                            Text(
                                text = pack.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) style.onPrimary.copy(alpha = 0.85f) else style.text2
                            )
                        }
                    }
                }
            }

            CairnSunkenBox {
                Text(
                    text = "Contrast Audit Sandbox",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = onTestLowContrast,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "Test Low Contrast (Rollback)",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.danger,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CairnSecondaryButton(
                        onClick = onRestoreCrispInk,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restore Crisp Ink", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
                themeAudit?.checks?.take(6)?.forEach { chk ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${chk.mode} · ${chk.pairLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text2
                        )
                        Text(
                            text = "${chk.ratio}:1 (${if (chk.passed) "PASS" else "<${chk.minRequired}:1"})",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = if (chk.passed) style.ok else style.danger
                        )
                    }
                }
            }
        }

        // 2. Local Font Packs & Accessibility Scale
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("2. LOCAL FONT PACKS & SCALING", style = CairnSectionKicker, color = style.text2)
                Text(
                    text = "${String.format(Locale.US, "%.2f", resolvedFontScale)}x · Allowlisted",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.emberText
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PluginAppearanceAndMediaEngine.BUILTIN_FONT_PACKS.forEach { fp ->
                    CairnSelectChip(
                        label = fp.name,
                        selected = selection.fontPackId == fp.packId,
                        onClick = { onSelectFontPack(fp.packId) }
                    )
                }
            }

            Text(
                text = "Dynamic Text Scale (0.9x – 2.0x): ${String.format(Locale.US, "%.2f", resolvedFontScale)}x",
                style = MaterialTheme.typography.bodySmall,
                color = style.text
            )
            CairnSlider(
                value = resolvedFontScale.toFloat(),
                onValueChange = { onUpdateFontScale(it.toDouble()) },
                valueRange = 0.9f..2.0f,
                steps = 21
            )
        }

        // 3. Motion Presets & Reduced-Motion Override
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("3. MOTION PRESETS & REDUCED-MOTION", style = CairnSectionKicker, color = style.text2)
                Text(
                    text = "${resolvedMotion.effectiveDurationMs}ms (${resolvedMotion.motionMode})",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text2
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PluginAppearanceAndMediaEngine.BUILTIN_MOTION_PACKS.forEach { mp ->
                    CairnSelectChip(
                        label = mp.name,
                        selected = selection.motionPackId == mp.packId,
                        onClick = { onSelectMotionPack(mp.packId) }
                    )
                }
            }

            CairnSwitch(
                label = "Simulate Host Reduced Motion Lock (forces 0ms)",
                checked = selection.reducedMotionEnabled,
                onCheckedChange = onToggleReducedMotion
            )
        }

        // 4. Offline Non-Alarm Mindfulness Bells & Guarded Ringtone API
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("4. MINDFULNESS AUDIO & GUARDED CUE API", style = CairnSectionKicker, color = style.text2)
                CairnTagBadge(text = "AlarmManager Untouched")
            }

            PluginAppearanceAndMediaEngine.BUILTIN_AUDIO_PACK.tones.forEach { tone ->
                val isAssigned = selection.mindfulnessCueToneId == tone.toneId
                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                    Text(
                        text = tone.label + if (isAssigned) " (Active Mindfulness Cue)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "${tone.frequenciesHz.joinToString("/")} Hz · ${tone.durationMs}ms · ${tone.channelIsolation}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnSecondaryButton(
                            onClick = { onPreviewTone(tone.toneId) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Preview Chime", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnPrimaryButton(
                            onClick = { onAssignMindfulnessCue(tone.toneId) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Set Mindfulness Cue", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            Text(
                text = ringtoneStatusMessage,
                style = MaterialTheme.typography.labelSmall,
                color = style.text2,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        // 5. Watch / Dial Catalog (Preview Only)
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("5. WATCH & DIAL CATALOG (OFFLINE PREVIEW)", style = CairnSectionKicker, color = style.text2)
                CairnTagBadge(text = "PREVIEW ONLY · NO SDK", isEmber = true)
            }

            PluginAppearanceAndMediaEngine.BUILTIN_WATCH_DIAL_CATALOG.forEach { dial ->
                val active = selection.selectedWatchDialId == dial.dialId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .clickable(role = Role.Button) { onSelectWatchDial(dial.dialId) }
                        .semantics {
                            role = Role.Button
                            selected = active
                        },
                    shape = RoundedCornerShape(style.controlCorner),
                    color = if (active) style.emberSoft else style.surfaceSunken,
                    border = BorderStroke(1.dp, if (active) style.ember else style.line),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val arcColor = if (dial.accentToken == "secondary") style.ember else style.primary
                        val trackColor = style.lineStrong
                        Canvas(modifier = Modifier.size(40.dp)) {
                            val stroke = 3.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke)
                            )
                            drawArc(
                                color = arcColor,
                                startAngle = -90f,
                                sweepAngle = if (dial.showsNextBlockWindow) 240f else 290f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dial.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "${dial.layout} · ${if (dial.showsNextBlockWindow) "Next Block" else "Calm Ring"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = style.line)
            Text(
                text = "Hardware smartwatch pairing stays disabled until an offline wearable companion SDK is chosen.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
        }
    }
}
