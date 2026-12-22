package com.selfcarehero.nativeapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.plugins.AiDraftValidationPreview
import com.selfcarehero.nativeapp.plugins.DraftLoadIntoBuilderResult
import com.selfcarehero.nativeapp.plugins.ExportContextPreview
import com.selfcarehero.nativeapp.plugins.InstalledPluginRecord
import com.selfcarehero.nativeapp.plugins.PluginValidationIssue
import com.selfcarehero.nativeapp.plugins.PluginVisualBuilderEngine
import com.selfcarehero.nativeapp.plugins.PreExportGateReport
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.util.Locale

@Composable
internal fun LoadBloomDraftIntoBuilderDialog(
    onChooseFile: (android.net.Uri, (DraftLoadIntoBuilderResult) -> Unit) -> Unit,
    onLoadJson: (String) -> DraftLoadIntoBuilderResult,
    onCopyErrors: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var rawJson by rememberSaveable { mutableStateOf("") }
    var lastResult by remember { mutableStateOf<DraftLoadIntoBuilderResult?>(null) }

    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onChooseFile(uri) { res ->
                lastResult = res
                if (res.accepted) onDismiss()
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp).imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Load .bloomdraft.json into Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = style.text, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }
                Text(
                    text = "Validates strict JSON/S2/v1 schema BEFORE opening. Invalid external drafts are rejected without overwriting your current studio draft.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = {
                            runCatching { openLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Pick File") }
                    CairnPrimaryButton(
                        onClick = {
                            val res = onLoadJson(rawJson)
                            lastResult = res
                            if (res.accepted) onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Load Text") }
                }
                OutlinedTextField(
                    value = rawJson,
                    onValueChange = { rawJson = it },
                    label = { Text("Paste .bloomdraft.json") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 200.dp)
                )
                lastResult?.takeIf { !it.accepted }?.let { failed ->
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.dangerSoft,
                        border = BorderStroke(1.dp, style.danger.copy(alpha = 0.65f)),
                        tonalElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Draft Rejected (active studio draft unchanged):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = style.danger)
                            Text(failed.rejectionReason ?: "Invalid draft", style = MaterialTheme.typography.labelSmall, color = style.danger)
                            CairnSecondaryButton(
                                onClick = { onCopyErrors(failed.issues.joinToString("\n") { "[${it.code}] ${it.message}" }.ifBlank { failed.rejectionReason.orEmpty() }) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Copy errors") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExportBloomDraftDialog(
    fileName: String,
    rawJson: String,
    onSaveToUri: (android.net.Uri) -> Unit,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onSaveToUri(uri)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp).imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Export Draft ($fileName)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = style.text, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }
                Text("Status: ${PluginVisualBuilderEngine.LOCAL_DRAFT_TRUST_BANNER}. Shareable with another AI for edits.", style = MaterialTheme.typography.labelSmall, color = style.text2)
                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                    Text(
                        text = rawJson.take(2_500) + if (rawJson.length > 2_500) "\n... (${rawJson.length - 2_500} more chars)" else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = { runCatching { saveLauncher.launch(fileName) } },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save .bloomdraft.json") }
                    CairnSecondaryButton(onClick = onCopy) { Text("Copy") }
                }
            }
        }
    }
}

@Composable
internal fun PreExportGatesDialog(
    report: PreExportGateReport,
    onClickIssue: (PluginValidationIssue) -> Unit,
    onProceedExportZip: () -> Unit,
    onProceedStage: () -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, if (report.allPassed) style.ok.copy(alpha = 0.6f) else style.danger.copy(alpha = 0.7f)),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().heightIn(max = 680.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (report.allPassed) "All 10 Export Gates Passed" else "Export Blocked (Fix Failing Gates)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (report.allPassed) style.ok else style.danger,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }

                report.gates.forEach { gate ->
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (gate.passed) style.okSoft else style.dangerSoft,
                        border = BorderStroke(1.dp, if (gate.passed) style.ok.copy(alpha = 0.45f) else style.danger.copy(alpha = 0.55f)),
                        tonalElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    if (gate.passed) CairnIcons.CheckCircle2 else CairnIcons.AlertTriangle,
                                    contentDescription = if (gate.passed) "Passed" else "Failed",
                                    tint = if (gate.passed) style.ok else style.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("${gate.gateNumber}. ${gate.name}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = style.text)
                            }
                            Text(gate.detail, style = MaterialTheme.typography.labelSmall, color = style.text2)
                            gate.blockingIssues.firstOrNull()?.let { firstErr ->
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(style.smallCorner))
                                        .clickable(role = Role.Button) { onClickIssue(firstErr) }
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = "Inspect [${firstErr.code}] ->",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.danger,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (report.allPassed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = onProceedExportZip, modifier = Modifier.weight(1f)) {
                            Text("Save .bloomplugin")
                        }
                        CairnPrimaryButton(onClick = onProceedStage, modifier = Modifier.weight(1f)) {
                            Text("Stage for Install")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExportContextDialog(
    preview: ExportContextPreview,
    installedPlugins: List<InstalledPluginRecord>,
    onRegenerate: (prompt: String, includeInstalledMetadata: Boolean, attachedPluginId: String?) -> Unit,
    onSaveToUri: (android.net.Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val clipboard = LocalClipboardManager.current
    var promptText by rememberSaveable { mutableStateOf("") }
    var includeInstalledMeta by rememberSaveable { mutableStateOf(false) }
    var attachedPluginId by rememberSaveable { mutableStateOf<String?>(null) }

    val saveMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            onSaveToUri(uri)
        }
    }

    val kbText = String.format(Locale.US, "%.1f KB", preview.byteSize / 1024.0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Export Context (Offline AI Spec)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = style.text,
                        modifier = Modifier.weight(1f).padding(end = 8.dp).semantics { heading() }
                    )
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }

                Text(
                    text = "File: ${preview.fileName} • Size: $kbText (${preview.byteSize} bytes • ${preview.lineCount} lines)",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = CairnMonoFamily,
                    color = style.emberText,
                    fontWeight = FontWeight.SemiBold
                )

                CairnSunkenBox(
                    borderColor = if (preview.redactionPassed) style.ok.copy(alpha = 0.45f) else style.danger.copy(alpha = 0.6f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text(
                        "Privacy & Redaction Guard: ${if (preview.redactionPassed) "VERIFIED CLEAN" else "BLOCKED"}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (preview.redactionPassed) style.ok else style.danger
                    )
                    Text(preview.privacyNotice, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("What do you want to make? (optional)") },
                    placeholder = { Text("e.g., A quiet breathing reflection timer or habit check-in...") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .clickable(role = Role.Switch) {
                            includeInstalledMeta = !includeInstalledMeta
                            onRegenerate(promptText, includeInstalledMeta, attachedPluginId)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Include installed plugin IDs & versions (metadata only)",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSwitch(
                        checked = includeInstalledMeta,
                        onCheckedChange = {
                            includeInstalledMeta = it
                            onRegenerate(promptText, it, attachedPluginId)
                        },
                        contentDescriptionLabel = "Include installed plugin IDs and versions"
                    )
                }

                if (installedPlugins.isNotEmpty()) {
                    Text(
                        text = "Optionally attach one plugin's package files (never its stored records):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(
                            label = "None",
                            selected = attachedPluginId == null,
                            onClick = {
                                attachedPluginId = null
                                onRegenerate(promptText, includeInstalledMeta, null)
                            },
                            isEmberHighlight = true
                        )
                        installedPlugins.forEach { rec ->
                            CairnSelectChip(
                                label = "${rec.displayName} v${rec.activeVersion}",
                                selected = attachedPluginId == rec.pluginId,
                                onClick = {
                                    attachedPluginId = rec.pluginId
                                    onRegenerate(promptText, includeInstalledMeta, rec.pluginId)
                                },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                CairnSecondaryButton(
                    onClick = { onRegenerate(promptText, includeInstalledMeta, attachedPluginId) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update Preview with Request & Options")
                }

                Text("Included:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = style.text)
                preview.includedSummary.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
                Text("Strictly Excluded:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = style.emberText)
                preview.excludedSummary.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.labelSmall, color = style.text2)
                }

                Text("Markdown Preview:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = style.text)
                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 200.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = preview.markdownContent.take(6_000) + if (preview.markdownContent.length > 6_000) "\n\n... (${preview.markdownContent.length - 6_000} more characters in saved file) ..." else "",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(
                        onClick = { runCatching { saveMarkdownLauncher.launch(preview.fileName) } },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(CairnIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save .md File")
                    }
                    CairnSecondaryButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(preview.markdownContent))
                            onRegenerate(promptText, includeInstalledMeta, attachedPluginId)
                        }
                    ) {
                        Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy All")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImportAiDraftDialog(
    preview: AiDraftValidationPreview?,
    onChooseFile: (android.net.Uri, (String) -> Unit) -> Unit,
    onValidateText: (String) -> Unit,
    onCopyErrors: (String) -> Unit,
    onStageDraft: () -> Unit,
    onOpenInBuilder: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var draftText by rememberSaveable { mutableStateOf("") }
    val openDraftLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onChooseFile(uri) { loaded -> draftText = loaded }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .imePadding(),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Import AI Draft (.bloomdraft.json)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = style.text,
                        modifier = Modifier.weight(1f).padding(end = 8.dp).semantics { heading() }
                    )
                    CairnSecondaryButton(onClick = onDismiss) { Text("Close") }
                }

                Text(
                    text = "Text files only (.json, .md, .txt, static .svg). Cairn validates against S2/v1 rules first, computes real SHA-256 checksums, and marks the package local and unsigned.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = { runCatching { openDraftLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) } }
                    ) {
                        Icon(CairnIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose .bloomdraft.json")
                    }
                    CairnPrimaryButton(
                        onClick = { onValidateText(draftText) }
                    ) {
                        Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Validate Draft")
                    }
                }

                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    label = { Text("Paste .bloomdraft.json text") },
                    placeholder = { Text("""{"draftFormat":1,"contextVersion":"3.5.0/api-1","files":[...]}""") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 200.dp)
                )

                preview?.let { res ->
                    res.contextVersionWarning?.let { warnMsg ->
                        CairnSunkenBox(
                            borderColor = style.warn.copy(alpha = 0.5f),
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    CairnIcons.AlertTriangle,
                                    contentDescription = null,
                                    tint = style.warn,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(warnMsg, style = MaterialTheme.typography.labelSmall, color = style.text)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (res.valid) style.surfaceRaised else style.dangerSoft,
                        border = BorderStroke(
                            1.dp,
                            if (res.valid) style.ok.copy(alpha = 0.5f) else style.danger.copy(alpha = 0.65f)
                        ),
                        tonalElevation = 0.dp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!res.valid) {
                                Text(
                                    text = "Draft Validation Rejected",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = style.danger
                                )
                                res.issues.filter { it.severity == "error" }.forEach { err ->
                                    Text(
                                        text = "• [${err.code}] ${err.message}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.danger
                                    )
                                }
                                CairnSecondaryButton(
                                    onClick = { onCopyErrors(res.copyableErrorText) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy errors")
                                }
                            } else {
                                Text(
                                    text = "${res.displayName} (v${res.version}) • ${res.layoutType}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = style.text
                                )
                                Text(
                                    text = "Plugin ID: ${res.pluginId} • Trust: LOCAL & UNSIGNED (${res.signatureLabel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    text = "Data Summary: ${res.dataEffectSummary} • Storage Namespace: ${res.storageNamespace} (${res.storageQuotaBytes} B max)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                                Text(
                                    text = "Capabilities Requested: ${res.requestedCapabilities.joinToString().ifBlank { "none" }} • Slots: ${res.targetSlots.joinToString()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                                Text(
                                    text = "Checksums Generated After Validation: ${res.generatedSha256Sums.size} file(s) hashed • Manifest SHA-256: ${res.manifestSha256.take(16)}...",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.ok
                                )
                                res.issues.filter { it.severity == "warning" && it.code != "OLDER_CONTEXT_VERSION" }.forEach { warn ->
                                    Text("• [${warn.code}] ${warn.message}", style = MaterialTheme.typography.labelSmall, color = style.warn)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    CairnSecondaryButton(
                                        onClick = onOpenInBuilder,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Open in Builder")
                                    }
                                    CairnPrimaryButton(
                                        onClick = onStageDraft,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Stage Validated Draft")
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
