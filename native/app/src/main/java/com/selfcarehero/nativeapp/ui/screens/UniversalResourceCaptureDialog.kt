package com.selfcarehero.nativeapp.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.domain.CommitImportOptions
import com.selfcarehero.nativeapp.domain.CuratedResourceEngine
import com.selfcarehero.nativeapp.domain.CuratedResourceKinds
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.DuplicateResolutionActions
import com.selfcarehero.nativeapp.domain.ResearchPack
import com.selfcarehero.nativeapp.domain.SafeExternalLinkPolicy
import com.selfcarehero.nativeapp.domain.TargetPackModes
import com.selfcarehero.nativeapp.domain.WholeLifeDomainCatalog
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.acceptCuratedClassification
import com.selfcarehero.nativeapp.ui.archiveCuratedResource
import com.selfcarehero.nativeapp.ui.clearStagedResourcePreview
import com.selfcarehero.nativeapp.ui.commitStagedResourceImport
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.dismissResourceCapture
import com.selfcarehero.nativeapp.ui.markCuratedSourceStatus
import com.selfcarehero.nativeapp.ui.rejectCuratedClassification
import com.selfcarehero.nativeapp.ui.removeStagedResourceItem
import com.selfcarehero.nativeapp.ui.softDeleteCuratedResource
import com.selfcarehero.nativeapp.ui.stageResourceBulkText
import com.selfcarehero.nativeapp.ui.stageResourceFilesFromUris
import com.selfcarehero.nativeapp.ui.stageResourceMultiUrl
import com.selfcarehero.nativeapp.ui.stageResourceUrl
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.unlinkCuratedEntity
import com.selfcarehero.nativeapp.ui.updateStagedResourceItem

private enum class CaptureTab(val id: String, val label: String) {
    URL("url", "Single URL"),
    MULTI_URL("multi_url", "Multi-URL"),
    BULK_PACK("bulk_pack", "Bulk Pack"),
    FILES("files", "Files & PDF")
}

private val SELECTABLE_KIND_CHIPS = listOf(
    CuratedResourceKinds.WEB_ARTICLE to "Article",
    CuratedResourceKinds.ACADEMIC_PAPER to "Paper",
    CuratedResourceKinds.BOOK to "Book",
    CuratedResourceKinds.COURSE to "Course",
    CuratedResourceKinds.VIDEO to "Video",
    CuratedResourceKinds.PDF to "PDF",
    CuratedResourceKinds.OFFICIAL_DOCS to "Docs",
    CuratedResourceKinds.TOOL to "Tool",
    CuratedResourceKinds.RESEARCH_NOTE to "Note"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniversalResourceCaptureDialog(
    viewModel: SanctuaryViewModel,
    onDismiss: () -> Unit,
    onCommitDoneNavigateToResources: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val appState by viewModel.appState.collectAsState()
    val stagedPreview by viewModel.stagedResourcePreview.collectAsState()
    val lookupBusy by viewModel.resourceLookupBusy.collectAsState()
    val lookupStatus by viewModel.resourceLookupStatus.collectAsState()
    val lastCommit by viewModel.lastImportCommitResult.collectAsState()

    var activeTabId by rememberSaveable { mutableStateOf(CaptureTab.URL.id) }
    var urlInput by rememberSaveable { mutableStateOf("") }
    var urlTitleInput by rememberSaveable { mutableStateOf("") }
    var urlNotesInput by rememberSaveable { mutableStateOf("") }
    var multiUrlInput by rememberSaveable { mutableStateOf("") }
    var bulkFormatMode by rememberSaveable { mutableStateOf("auto") }
    var bulkTextInput by rememberSaveable { mutableStateOf("") }

    var targetPackMode by rememberSaveable { mutableStateOf(TargetPackModes.RESOURCES_ONLY) }
    var newPackTitle by rememberSaveable { mutableStateOf("") }
    var newPackQuestion by rememberSaveable { mutableStateOf("") }
    var selectedExistingPackId by rememberSaveable { mutableStateOf<String?>(null) }

    val activeTab = CaptureTab.entries.firstOrNull { it.id == activeTabId } ?: CaptureTab.URL
    val existingPacks = appState.curatedLibrary?.researchPacks.orEmpty().filterNot { it.archived }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.stageResourceFilesFromUris(uris)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp)
                .widthIn(max = 680.dp)
                .heightIn(max = 760.dp)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Add & Import Resources",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "Local-first staging · explicit opt-in lookup · SSRF-guarded",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.dismissResourceCapture()
                            onDismiss()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = CairnIcons.X,
                            contentDescription = "Close resource capture",
                            tint = style.text2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(color = style.line)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Privacy & Safety mode disclosure
                    item(key = "capture_privacy_note") {
                        CairnSunkenBox {
                            Text(
                                text = "Local-only staging never connects to the network. Opt-in URL lookup runs a single bounded read (256 KB max, 5s timeout, private IPs blocked, zero remote uploads).",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }

                    // Mode tabs
                    item(key = "capture_tabs") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CaptureTab.entries.forEach { tab ->
                                CairnSelectChip(
                                    label = tab.label,
                                    selected = activeTab == tab,
                                    onClick = { activeTabId = tab.id },
                                    isEmberHighlight = activeTab == tab
                                )
                            }
                        }
                    }

                    // Input form by tab
                    when (activeTab) {
                        CaptureTab.URL -> {
                            item(key = "tab_url") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = urlInput,
                                        onValueChange = { urlInput = it },
                                        label = { Text("Resource URL (https:// or http://)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                            }
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = urlTitleInput,
                                        onValueChange = { urlTitleInput = it },
                                        label = { Text("Custom title (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = urlNotesInput,
                                        onValueChange = { urlNotesInput = it },
                                        label = { Text("Notes (optional)") },
                                        minLines = 2,
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CairnPrimaryButton(
                                            onClick = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                viewModel.stageResourceUrl(
                                                    rawUrl = urlInput,
                                                    customTitle = urlTitleInput,
                                                    notes = urlNotesInput,
                                                    optInFetchMetadata = false
                                                )
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Stage Local Only")
                                        }
                                        CairnSecondaryButton(
                                            onClick = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                viewModel.stageResourceUrl(
                                                    rawUrl = urlInput,
                                                    customTitle = urlTitleInput,
                                                    notes = urlNotesInput,
                                                    optInFetchMetadata = true
                                                )
                                            },
                                            enabled = !lookupBusy,
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(if (lookupBusy) "Looking up…" else "Try Opt-In Lookup")
                                        }
                                    }
                                }
                            }
                        }

                        CaptureTab.MULTI_URL -> {
                            item(key = "tab_multi_url") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = multiUrlInput,
                                        onValueChange = { multiUrlInput = it },
                                        label = { Text("Paste one URL or [Title](url) per line") },
                                        minLines = 4,
                                        maxLines = 8,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    CairnPrimaryButton(
                                        onClick = { viewModel.stageResourceMultiUrl(multiUrlInput) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Stage URL Batch")
                                    }
                                }
                            }
                        }

                        CaptureTab.BULK_PACK -> {
                            item(key = "tab_bulk") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            "auto" to "Auto Detect",
                                            "markdown" to "Markdown",
                                            "json" to "JSON Pack",
                                            "csv" to "CSV",
                                            "bibtex" to "BibTeX"
                                        ).forEach { (id, label) ->
                                            CairnSelectChip(
                                                label = label,
                                                selected = bulkFormatMode == id,
                                                onClick = { bulkFormatMode = id }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = bulkTextInput,
                                        onValueChange = { bulkTextInput = it },
                                        label = { Text("Paste Markdown Research, JSON, CSV, or BibTeX") },
                                        minLines = 5,
                                        maxLines = 10,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    CairnPrimaryButton(
                                        onClick = {
                                            viewModel.stageResourceBulkText(bulkTextInput, bulkFormatMode)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Stage Bulk Import")
                                    }
                                }
                            }
                        }

                        CaptureTab.FILES -> {
                            item(key = "tab_files") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Supported local files: .pdf (up to 10 MB), .md, .markdown, .txt, .json, .csv, .bib (up to 2 MB text). Multiple files can be selected cleanly.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                    CairnPrimaryButton(
                                        onClick = {
                                            runCatching {
                                                filePickerLauncher.launch(
                                                    arrayOf(
                                                        "application/pdf",
                                                        "text/*",
                                                        "application/json",
                                                        "*/*"
                                                    )
                                                )
                                            }.onFailure {
                                                viewModel.showToast("No compatible file picker app available.")
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(CairnIcons.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("Choose Local Files or PDFs")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Opt-in Lookup status / Retry
                    if (lookupBusy) {
                        item(key = "lookup_progress") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = style.ember,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Checking opt-in URL metadata…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                        }
                    }
                    val currentLookupStatus = lookupStatus
                    if (!currentLookupStatus.isNullOrBlank()) {
                        item(key = "lookup_status_banner") {
                            val isSuccess = currentLookupStatus.contains("succeeded", ignoreCase = true)
                            val borderColor = if (isSuccess) style.ok else style.warn
                            CairnCard(borderColor = borderColor) {
                                Text(
                                    text = currentLookupStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text
                                )
                                val retryUrl = urlInput.trim().ifEmpty {
                                    stagedPreview?.items?.firstOrNull()?.canonicalUrl
                                        ?: stagedPreview?.items?.firstOrNull()?.rawInputUrl.orEmpty()
                                }
                                if (!isSuccess && retryUrl.isNotBlank()) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            viewModel.stageResourceUrl(
                                                rawUrl = retryUrl,
                                                customTitle = urlTitleInput,
                                                notes = urlNotesInput,
                                                optInFetchMetadata = true
                                            )
                                        },
                                        enabled = !lookupBusy,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Retry Metadata Lookup")
                                    }
                                }
                            }
                        }
                    }

                    // Post-commit result banner
                    lastCommit?.let { commit ->
                        item(key = "commit_summary") {
                            CairnCard(borderColor = style.ok) {
                                Text(
                                    text = "Saved to Library (${commit.addedCount} added, ${commit.mergedCount} merged, ${commit.skippedCount} skipped)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.ok
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (onCommitDoneNavigateToResources != null) {
                                        CairnPrimaryButton(
                                            onClick = {
                                                viewModel.dismissResourceCapture()
                                                onDismiss()
                                                onCommitDoneNavigateToResources()
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Open Saved Resources")
                                        }
                                    }
                                    CairnSecondaryButton(
                                        onClick = { viewModel.clearStagedResourcePreview() },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Capture Another")
                                    }
                                }
                            }
                        }
                    }

                    // Staging Preview
                    stagedPreview?.let { preview ->
                        item(key = "staging_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Review Staged Import (${preview.items.size} item(s))",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    modifier = Modifier.semantics { heading() }
                                )
                                TextButton(
                                    onClick = { viewModel.clearStagedResourcePreview() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Clear", color = style.text2)
                                }
                            }
                        }

                        if (preview.errors.isNotEmpty()) {
                            item(key = "staging_errors") {
                                CairnCard(borderColor = style.danger) {
                                    Text(
                                        text = "Validation & Safety Checks (${preview.errors.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.danger
                                    )
                                    preview.errors.forEach { err ->
                                        Text(
                                            text = "• $err",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text
                                        )
                                    }
                                }
                            }
                        }

                        if (preview.warnings.isNotEmpty()) {
                            item(key = "staging_warnings") {
                                CairnCard(borderColor = style.warn) {
                                    Text(
                                        text = "Review Notices",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.warn
                                    )
                                    preview.warnings.forEach { w ->
                                        Text(
                                            text = "• $w",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text2
                                        )
                                    }
                                }
                            }
                        }

                        preview.packDraft?.let { draft ->
                            item(key = "staging_pack_draft") {
                                CairnCard(borderColor = style.categoryPalette("learning").border) {
                                    Text(
                                        text = "Detected Research Pack: ${draft.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    Text(
                                        text = "Question: ${draft.researchQuestion}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CairnTagBadge(text = "${draft.claims.size} claims")
                                        CairnTagBadge(text = "${draft.openQuestions.size} open questions")
                                        if (draft.hasUnresolvedCitations) {
                                            CairnTagBadge(text = "Unresolved citations flagged", isEmber = true)
                                        }
                                    }
                                }
                            }
                        }

                        items(preview.items, key = { it.tempId }) { item ->
                            CairnCard(
                                borderColor = if (item.valid) style.lineStrong else style.danger
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlowRow(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CairnTagBadge(
                                            text = if (item.valid) "Valid" else "Rejected",
                                            isEmber = !item.valid
                                        )
                                        item.extractionStatus?.let { st ->
                                            CairnTagBadge(text = st.replace('_', ' '))
                                        }
                                        if (item.needsCitationReview) {
                                            CairnTagBadge(text = "Needs citation check", isEmber = true)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (item.valid) {
                                            CairnSelectChip(
                                                label = if (item.include) "Included" else "Excluded",
                                                selected = item.include,
                                                onClick = {
                                                    viewModel.updateStagedResourceItem(item.tempId) {
                                                        it.copy(include = !it.include)
                                                    }
                                                }
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.removeStagedResourceItem(item.tempId) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = CairnIcons.Trash2,
                                                contentDescription = "Remove staged item",
                                                tint = style.text2,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                if (!item.error.isNullOrBlank()) {
                                    Text(
                                        text = item.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.danger
                                    )
                                } else {
                                    OutlinedTextField(
                                        value = item.title,
                                        onValueChange = { nextTitle ->
                                            viewModel.updateStagedResourceItem(item.tempId) {
                                                it.copy(title = nextTitle)
                                            }
                                        },
                                        label = { Text("Resource Title") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    item.duplicateMatch?.let { dup ->
                                        CairnSunkenBox {
                                            Text(
                                                text = "Possible duplicate matched by ${dup.reason} (${dup.confidence})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = style.warn
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(
                                                    DuplicateResolutionActions.SKIP_DUPLICATE to "Skip duplicate",
                                                    DuplicateResolutionActions.MERGE_INTO_EXISTING to "Merge existing",
                                                    DuplicateResolutionActions.ADD_NEW to "Add anyway"
                                                ).forEach { (actionId, actionLabel) ->
                                                    CairnSelectChip(
                                                        label = actionLabel,
                                                        selected = item.duplicateAction == actionId,
                                                        onClick = {
                                                            viewModel.updateStagedResourceItem(item.tempId) {
                                                                it.copy(duplicateAction = actionId)
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val isKnownChip = SELECTABLE_KIND_CHIPS.any { it.first == item.kind }
                                        if (!isKnownChip) {
                                            CairnSelectChip(
                                                label = item.kind,
                                                selected = true,
                                                onClick = {},
                                                isEmberHighlight = true
                                            )
                                        }
                                        SELECTABLE_KIND_CHIPS.forEach { (kindId, kindLabel) ->
                                            CairnSelectChip(
                                                label = kindLabel,
                                                selected = item.kind == kindId,
                                                onClick = {
                                                    viewModel.updateStagedResourceItem(item.tempId) {
                                                        it.copy(kind = kindId)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    val urlOrFile = item.canonicalUrl ?: item.sourceUrl ?: item.attachmentRef
                                    if (!urlOrFile.isNullOrBlank()) {
                                        Text(
                                            text = urlOrFile,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!item.extractionNote.isNullOrBlank()) {
                                        Text(
                                            text = item.extractionNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text3
                                        )
                                    }
                                }
                            }
                        }

                        // Target pack destination
                        if (preview.hasAnyValid) {
                            item(key = "staging_destination") {
                                CairnCard(borderColor = style.line) {
                                    Text(
                                        text = "Save Destination",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CairnSelectChip(
                                            label = "Saved Resources Only",
                                            selected = targetPackMode == TargetPackModes.RESOURCES_ONLY,
                                            onClick = { targetPackMode = TargetPackModes.RESOURCES_ONLY }
                                        )
                                        CairnSelectChip(
                                            label = "New Research Pack",
                                            selected = targetPackMode == TargetPackModes.NEW_PACK,
                                            onClick = { targetPackMode = TargetPackModes.NEW_PACK }
                                        )
                                        if (existingPacks.isNotEmpty()) {
                                            CairnSelectChip(
                                                label = "Existing Research Pack",
                                                selected = targetPackMode == TargetPackModes.EXISTING_PACK,
                                                onClick = {
                                                    targetPackMode = TargetPackModes.EXISTING_PACK
                                                    if (selectedExistingPackId == null) {
                                                        selectedExistingPackId = existingPacks.firstOrNull()?.id
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    if (targetPackMode == TargetPackModes.NEW_PACK) {
                                        OutlinedTextField(
                                            value = newPackTitle,
                                            onValueChange = { newPackTitle = it },
                                            label = {
                                                Text(
                                                    preview.packDraft?.title?.let { "Pack Title (default: $it)" }
                                                        ?: "Research Pack Title"
                                                )
                                            },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = newPackQuestion,
                                            onValueChange = { newPackQuestion = it },
                                            label = { Text("Research Question (optional)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else if (targetPackMode == TargetPackModes.EXISTING_PACK) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            existingPacks.forEach { pack ->
                                                CairnSelectChip(
                                                    label = pack.title,
                                                    selected = selectedExistingPackId == pack.id,
                                                    onClick = { selectedExistingPackId = pack.id }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "staging_commit_action") {
                                CairnPrimaryButton(
                                    onClick = {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        viewModel.commitStagedResourceImport(
                                            CommitImportOptions(
                                                targetPackMode = targetPackMode,
                                                existingPackId = selectedExistingPackId,
                                                newPackTitle = newPackTitle.ifBlank { null },
                                                newPackQuestion = newPackQuestion.ifBlank { null }
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Commit Staged Resources")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = style.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.dismissResourceCapture()
                            onDismiss()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CuratedCapturedResourceCard(
    record: CuratedResourceRecord,
    viewModel: SanctuaryViewModel,
    onInspect: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var expanded by rememberSaveable(record.id) { mutableStateOf(false) }
    var citationStyle by rememberSaveable(record.id) { mutableStateOf("plain") }
    val pal = style.categoryPalette("learning")

    CairnCard(borderColor = style.line) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val metaLine = listOfNotNull(
                    record.author?.takeIf { it.isNotBlank() },
                    record.publisher?.takeIf { it.isNotBlank() },
                    record.publishedDate?.takeIf { it.isNotBlank() },
                    record.provenance.replace('_', ' ')
                ).joinToString(" · ")
                if (metaLine.isNotBlank()) {
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = if (expanded) CairnIcons.ChevronUp else CairnIcons.ChevronDown,
                contentDescription = if (expanded) "Collapse resource details" else "Expand resource details",
                tint = style.text2,
                modifier = Modifier.size(18.dp)
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CairnTagBadge(
                text = record.kind.replace('_', ' '),
                tint = pal.ink,
                background = pal.soft,
                border = pal.border
            )
            record.domainId?.let { domId ->
                val domLabel = WholeLifeDomainCatalog.DOMAINS.find { it.id == domId }?.shortTitle ?: domId
                CairnTagBadge(text = domLabel)
            }
            record.classification?.let { cls ->
                val clsLabel = when (cls.status) {
                    "auto_applied" -> "Auto ${(cls.confidence * 100).toInt()}%"
                    "needs_review" -> "Review ${(cls.confidence * 100).toInt()}%"
                    "confirmed" -> "Confirmed"
                    "rejected" -> "Dismissed"
                    else -> "Unclassified"
                }
                CairnTagBadge(text = clsLabel, isEmber = cls.status == "needs_review")
            }
            CairnTagBadge(
                text = record.verificationStatus.replace('_', ' '),
                isEmber = record.verificationStatus == "broken_link"
            )
            record.extraMetadata["extractionStatus"]?.let { status ->
                CairnTagBadge(text = status.replace('_', ' '))
            }
            if (record.archived) {
                CairnTagBadge(text = "Archived", isEmber = true)
            }
        }

        if (!record.description.isNullOrBlank()) {
            Text(
                text = record.description,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2,
                maxLines = if (expanded) 8 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (record.linkedEntities.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                record.linkedEntities.take(4).forEach { lnk ->
                    CairnSelectChip(
                        label = "${lnk.label ?: lnk.id} ×",
                        selected = false,
                        onClick = { viewModel.unlinkCuratedEntity(record.id, lnk.type, lnk.id) }
                    )
                }
            }
        }

        if (expanded) {
            record.classification?.let { cls ->
                CairnSunkenBox {
                    Text(
                        text = "Why this was suggested (${cls.classifierVersion} · ${cls.origin})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = cls.rationale,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    cls.evidence.take(4).forEach { ev ->
                        Text(
                            text = "• ${ev.reason} (${ev.field})",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }

            if (record.userNotes.isNotBlank()) {
                CairnSunkenBox {
                    Text(
                        text = "Notes & Extracted Text",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = record.userNotes.take(900),
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }

            val formattedCitation = CuratedResourceEngine.formatCitation(record, citationStyle)
            CairnSunkenBox {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("plain" to "Plain", "apa_like" to "APA", "bibtex" to "BibTeX").forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = citationStyle == id,
                            onClick = { citationStyle = id }
                        )
                    }
                }
                Text(
                    text = formattedCitation,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text
                )
                CairnSecondaryButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(formattedCitation))
                        viewModel.showToast("Citation copied")
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Copy Citation")
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val clsStatus = record.classification?.status
            if (clsStatus == "needs_review" || clsStatus == "auto_applied") {
                CairnSecondaryButton(
                    onClick = { viewModel.acceptCuratedClassification(record.id) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Accept")
                }
                CairnSecondaryButton(
                    onClick = { viewModel.rejectCuratedClassification(record.id) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Dismiss")
                }
            }
            CairnSecondaryButton(
                onClick = {
                    val next = if (record.verificationStatus == "broken_link") "unverified" else "broken_link"
                    viewModel.markCuratedSourceStatus(record.id, next)
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (record.verificationStatus == "broken_link") "Clear Broken" else "Broken Link")
            }
            val safeUrl = record.canonicalUrl ?: record.sourceUrl
            if (!safeUrl.isNullOrBlank()) {
                CairnSecondaryButton(
                    onClick = {
                        if (!SafeExternalLinkPolicy.openSafeHttpUrl(context, safeUrl)) {
                            Toast.makeText(context, "Unable to open URL safely.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Open Link")
                }
            }
            CairnSecondaryButton(
                onClick = { viewModel.archiveCuratedResource(record.id, !record.archived) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (record.archived) "Restore" else "Archive")
            }
            if (onInspect != null) {
                CairnSecondaryButton(
                    onClick = onInspect,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Inspect")
                }
            }
            CairnSecondaryButton(
                onClick = { viewModel.softDeleteCuratedResource(record.id) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Delete")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CuratedResearchPackSummaryCard(
    pack: ResearchPack,
    resources: List<CuratedResourceRecord>,
    onShowToast: (String) -> Unit,
    onInspect: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var expanded by rememberSaveable(pack.id) { mutableStateOf(false) }
    var citeStyle by rememberSaveable(pack.id) { mutableStateOf("plain") }
    val pal = style.categoryPalette("deep-work")
    val unresolvedCount = pack.claims.count { it.status == "uncertain" || it.referenceIds.isEmpty() }

    CairnCard(borderColor = pal.border) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = pack.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = pack.researchQuestion,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2,
                    maxLines = if (expanded) 5 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (expanded) CairnIcons.ChevronUp else CairnIcons.ChevronDown,
                contentDescription = if (expanded) "Collapse research pack" else "Expand research pack",
                tint = style.text2,
                modifier = Modifier.size(18.dp)
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CairnTagBadge(
                text = "Research Pack",
                tint = pal.ink,
                background = pal.soft,
                border = pal.border
            )
            CairnTagBadge(text = "${pack.references.size} refs")
            CairnTagBadge(text = "${pack.claims.size} claims")
            if (unresolvedCount > 0) {
                CairnTagBadge(text = "$unresolvedCount unresolved citations", isEmber = true)
            }
            if (onInspect != null) {
                CairnSecondaryButton(
                    onClick = onInspect,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Audit Pack")
                }
            }
        }

        if (expanded) {
            if (pack.claims.isNotEmpty()) {
                CairnSunkenBox {
                    Text(
                        text = "Claims & Evidence",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    pack.claims.forEach { claim ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "• ${claim.statement}",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                            Text(
                                text = "Status: ${claim.status} · Strength: ${claim.evidenceStrength} · Refs: ${claim.referenceIds.size}${if (claim.isGenerated) " · Generated" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }
                }
            }

            if (pack.references.isNotEmpty()) {
                CairnSunkenBox {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Citations & Sources",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("plain" to "Plain", "apa_like" to "APA", "bibtex" to "BibTeX").forEach { (id, label) ->
                                CairnSelectChip(
                                    label = label,
                                    selected = citeStyle == id,
                                    onClick = { citeStyle = id }
                                )
                            }
                        }
                    }
                    pack.references.forEach { ref ->
                        val res = resources.find { it.id == ref.resourceId }
                        val citation = if (res != null) {
                            CuratedResourceEngine.formatCitation(res, citeStyle)
                        } else {
                            listOfNotNull(ref.citationText, ref.url).joinToString(" — ")
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "[${ref.role}] ${citation.ifBlank { ref.resourceId }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CairnSecondaryButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(citation))
                                        onShowToast("Reference citation copied")
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Copy")
                                }
                                val linkUrl = res?.canonicalUrl ?: res?.sourceUrl ?: ref.url
                                if (!linkUrl.isNullOrBlank()) {
                                    CairnSecondaryButton(
                                        onClick = {
                                            if (!SafeExternalLinkPolicy.openSafeHttpUrl(context, linkUrl)) {
                                                Toast.makeText(context, "Unsafe link blocked.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Open Source")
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
