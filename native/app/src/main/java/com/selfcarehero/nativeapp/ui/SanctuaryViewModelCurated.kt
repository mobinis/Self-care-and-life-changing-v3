package com.selfcarehero.nativeapp.ui

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.data.ShareIntentResourceExtractor
import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.CommitImportOptions
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.CuratedNetworkSafety
import com.selfcarehero.nativeapp.domain.CuratedResourceClassifier
import com.selfcarehero.nativeapp.domain.CuratedResourceEngine
import com.selfcarehero.nativeapp.domain.CuratedResourceImportEngine
import com.selfcarehero.nativeapp.domain.ImportStagePreview
import com.selfcarehero.nativeapp.domain.ResearchDiscoveryEngine
import com.selfcarehero.nativeapp.domain.ResourceEntityLink
import com.selfcarehero.nativeapp.domain.ResourceMetadataPatch
import com.selfcarehero.nativeapp.domain.StagedImportResource
import com.selfcarehero.nativeapp.domain.UrlMetadataFetchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private fun SanctuaryViewModel.isCuratedVaultLocked(): Boolean {
    if (vaultLoadState.value is VaultLoadState.LockedOrCorrupt) {
        showToast("Vault is locked or unreadable — unlock or restore before making changes.")
        return true
    }
    return false
}

fun SanctuaryViewModel.openResourceCapture() {
    if (isCuratedVaultLocked()) return
    _resourceLookupStatus.value = null
    _lastImportCommitResult.value = null
    _showResourceCapture.value = true
}

fun SanctuaryViewModel.dismissResourceCapture() {
    _showResourceCapture.value = false
    _resourceLookupBusy.value = false
    _resourceLookupStatus.value = null
}

fun SanctuaryViewModel.clearStagedResourcePreview() {
    _stagedResourcePreview.value = null
    _lastImportCommitResult.value = null
    _resourceLookupStatus.value = null
}

fun SanctuaryViewModel.stageSharedIntent(intent: Intent) {
    if (!ShareIntentResourceExtractor.isShareIntent(intent)) return
    viewModelScope.launch(Dispatchers.IO) {
        val currentState = appState.value
        val preview = ShareIntentResourceExtractor.extractFromIntent(
            context = getApplication(),
            intent = intent,
            state = currentState
        ) ?: return@launch
        _stagedResourcePreview.value = preview
        _lastImportCommitResult.value = null
        _resourceLookupStatus.value = null
        _showResourceCapture.value = true
    }
}

fun SanctuaryViewModel.stageResourceUrl(
    rawUrl: String,
    customTitle: String? = null,
    customKind: String? = null,
    notes: String = "",
    optInFetchMetadata: Boolean = false
) {
    _lastImportCommitResult.value = null
    _resourceLookupStatus.value = null
    val base = CuratedResourceImportEngine.stageUrlInput(
        rawUrl = rawUrl,
        state = appState.value,
        customTitle = customTitle,
        customKind = customKind,
        notes = notes,
        provenance = "manual"
    )
    _stagedResourcePreview.value = base
    if (!optInFetchMetadata || !base.hasAnyValid) return

    _resourceLookupBusy.value = true
    viewModelScope.launch(Dispatchers.IO) {
        val result = CuratedNetworkSafety.fetchSafeMetadata(rawUrl)
        _resourceLookupBusy.value = false
        when (result) {
            is UrlMetadataFetchResult.Failure -> {
                _resourceLookupStatus.value = result.error
            }
            is UrlMetadataFetchResult.Success -> {
                val curr = _stagedResourcePreview.value ?: return@launch
                if (curr.items.isNotEmpty()) {
                    val first = curr.items.first()
                    val updatedFirst = first.copy(
                        title = customTitle?.trim()?.ifEmpty { null } ?: result.title ?: first.title,
                        description = result.description ?: first.description,
                        author = result.author ?: first.author,
                        publisher = result.publisher ?: first.publisher,
                        publishedDate = result.publishedDate ?: first.publishedDate,
                        canonicalUrl = result.canonicalUrl ?: first.canonicalUrl,
                        extractionStatus = "url_metadata",
                        extractionNote = "Fetched opt-in HTML metadata locally (bounded 256 KB read)."
                    )
                    _stagedResourcePreview.value = curr.copy(items = listOf(updatedFirst) + curr.items.drop(1))
                    _resourceLookupStatus.value = "Metadata lookup succeeded and merged into staged preview."
                }
            }
        }
    }
}

fun SanctuaryViewModel.stageResourceMultiUrl(rawText: String) {
    _lastImportCommitResult.value = null
    _resourceLookupStatus.value = null
    _stagedResourcePreview.value = CuratedResourceImportEngine.stageMultiUrlLines(
        rawText = rawText,
        state = appState.value,
        provenance = "manual"
    )
}

fun SanctuaryViewModel.stageResourceBulkText(rawText: String, formatMode: String = "auto") {
    _lastImportCommitResult.value = null
    _resourceLookupStatus.value = null
    val trimmed = rawText.trim()
    if (trimmed.isEmpty()) {
        _stagedResourcePreview.value = ImportStagePreview(
            format = "markdown_pack",
            errors = listOf("Paste Markdown research, JSON, CSV, or BibTeX content before staging."),
            hasAnyValid = false
        )
        return
    }
    val resolved = if (formatMode == "auto") {
        when {
            trimmed.startsWith("{") || trimmed.startsWith("[") -> "json"
            Regex("@[a-zA-Z]+\\s*\\{").containsMatchIn(trimmed) -> "bibtex"
            Regex("^(title|name)\\s*,|,\\s*(url|link)\\s*(,|$)", RegexOption.IGNORE_CASE)
                .containsMatchIn(trimmed.lineSequence().firstOrNull().orEmpty()) -> "csv"
            else -> "markdown"
        }
    } else {
        formatMode
    }
    val current = appState.value
    _stagedResourcePreview.value = when (resolved) {
        "json" -> CuratedResourceImportEngine.stageJsonResearchPack(trimmed, current)
        "csv" -> CuratedResourceImportEngine.stageCsvImport(trimmed, current)
        "bibtex" -> CuratedResourceImportEngine.stageBibtexImport(trimmed, current)
        else -> CuratedResourceImportEngine.stageMarkdownResearchPack(trimmed, current)
    }
}

fun SanctuaryViewModel.stageResourceFilesFromUris(uris: List<Uri>) {
    if (uris.isEmpty()) return
    _lastImportCommitResult.value = null
    _resourceLookupStatus.value = null
    viewModelScope.launch(Dispatchers.IO) {
        val current = appState.value
        val combinedItems = mutableListOf<StagedImportResource>()
        val combinedErrors = mutableListOf<String>()
        val combinedWarnings = mutableListOf<String>()
        var draft = _stagedResourcePreview.value?.packDraft
        var format = "file_text"
        for (uri in uris) {
            val single = ShareIntentResourceExtractor.extractUriSafely(getApplication(), uri, current)
            format = single.format
            combinedItems.addAll(single.items)
            combinedErrors.addAll(single.errors)
            combinedWarnings.addAll(single.warnings)
            if (draft == null && single.packDraft != null) draft = single.packDraft
        }
        _stagedResourcePreview.value = ImportStagePreview(
            format = format,
            items = combinedItems,
            packDraft = draft,
            errors = combinedErrors,
            warnings = combinedWarnings,
            hasAnyValid = combinedItems.any { it.valid } || (draft?.claims?.isNotEmpty() == true)
        )
    }
}

fun SanctuaryViewModel.updateStagedResourceItem(
    tempId: String,
    transform: (StagedImportResource) -> StagedImportResource
) {
    val curr = _stagedResourcePreview.value ?: return
    _stagedResourcePreview.value = curr.copy(
        items = curr.items.map { item -> if (item.tempId == tempId) transform(item) else item }
    )
}

fun SanctuaryViewModel.removeStagedResourceItem(tempId: String) {
    val curr = _stagedResourcePreview.value ?: return
    val nextItems = curr.items.filterNot { it.tempId == tempId }
    _stagedResourcePreview.value = curr.copy(
        items = nextItems,
        hasAnyValid = nextItems.any { it.valid } || (curr.packDraft?.claims?.isNotEmpty() == true)
    )
}

fun SanctuaryViewModel.commitStagedResourceImport(options: CommitImportOptions) {
    if (isCuratedVaultLocked()) return
    val preview = _stagedResourcePreview.value ?: return
    val currSnapshot = appState.value
    val committed = CuratedResourceImportEngine.commitStagedImport(
        currentLibrary = currSnapshot.curatedLibrary,
        preview = preview,
        options = options,
        fullState = currSnapshot
    )
    updateState(rescheduleAlarms = false) { s ->
        val next = CuratedResourceImportEngine.commitStagedImport(
            currentLibrary = s.curatedLibrary,
            preview = preview,
            options = options,
            fullState = s
        )
        s.copy(curatedLibrary = next.nextLibrary)
    }
    _lastImportCommitResult.value = committed
    val summaryParts = buildList {
        if (committed.addedCount > 0) add("${committed.addedCount} added")
        if (committed.mergedCount > 0) add("${committed.mergedCount} merged")
        if (committed.skippedCount > 0) add("${committed.skippedCount} skipped")
        if (committed.committedPackId != null) add("Research Pack saved")
    }
    if (summaryParts.isNotEmpty()) {
        showToast("Import complete: ${summaryParts.joinToString(" · ")}")
    } else if (committed.failedCount > 0) {
        showToast("Import had ${committed.failedCount} rejected item(s)")
    }
}

fun SanctuaryViewModel.archiveCuratedResource(resourceId: String, archived: Boolean) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = CuratedResourceEngine.archiveResource(lib, resourceId, archived, nowMs))
    }
    showToast(if (archived) "Archived resource" else "Unarchived resource")
}

fun SanctuaryViewModel.softDeleteCuratedResource(resourceId: String) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = CuratedResourceEngine.softDeleteResource(lib, resourceId, nowMs))
    }
    showToast("Moved resource to deleted archive")
}

fun SanctuaryViewModel.restoreDeletedCuratedResource(resourceId: String) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = CuratedResourceEngine.restoreDeletedResource(lib, resourceId, nowMs))
    }
    showToast("Restored deleted resource")
}

fun SanctuaryViewModel.acceptCuratedClassification(resourceId: String) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = CuratedResourceClassifier.acceptClassificationSuggestion(lib, resourceId, nowMs))
    }
    showToast("Classification confirmed")
}

fun SanctuaryViewModel.rejectCuratedClassification(resourceId: String, rejectedDomainIds: List<String>? = null) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = CuratedResourceClassifier.rejectClassificationSuggestion(lib, resourceId, rejectedDomainIds, nowMs))
    }
    showToast("Suggestion dismissed and remembered")
}

fun SanctuaryViewModel.updateCuratedClassification(
    resourceId: String,
    confirmedDomainIds: List<String>,
    confirmedKind: String? = null,
    userTags: List<String>? = null
) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(
            curatedLibrary = CuratedResourceClassifier.confirmUserClassification(
                library = lib,
                resourceId = resourceId,
                confirmedDomainIds = confirmedDomainIds,
                confirmedKind = confirmedKind,
                userTags = userTags,
                nowMs = nowMs
            )
        )
    }
    showToast("Updated resource classification")
}

fun SanctuaryViewModel.unlinkCuratedEntity(resourceId: String, entityType: String, entityId: String) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = CuratedResourceClassifier.unlinkEntityFromResource(lib, resourceId, entityType, entityId, nowMs))
    }
    showToast("Removed link from resource")
}

fun SanctuaryViewModel.markCuratedSourceStatus(resourceId: String, status: String) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = CuratedResourceClassifier.markSourceAvailability(lib, resourceId, status, nowMs))
    }
    showToast(if (status == "broken_link") "Marked source as broken link (kept)" else "Updated source status")
}

fun SanctuaryViewModel.reclassifyPendingCuratedResources() {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = CuratedResourceClassifier.reclassifyPendingResources(lib, s, nowMs))
    }
    showToast("Reclassified pending resources safely")
}

fun SanctuaryViewModel.openCuratedResourceDetail(resourceId: String) {
    _selectedResearchPackId.value = null
    _selectedCuratedResourceId.value = resourceId
}

fun SanctuaryViewModel.dismissCuratedResourceDetail() {
    _selectedCuratedResourceId.value = null
}

fun SanctuaryViewModel.openResearchPackDetail(packId: String) {
    _selectedCuratedResourceId.value = null
    _selectedResearchPackId.value = packId
}

fun SanctuaryViewModel.dismissResearchPackDetail() {
    _selectedResearchPackId.value = null
}

fun SanctuaryViewModel.updateCuratedResourceMetadata(resourceId: String, patch: ResourceMetadataPatch) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = ResearchDiscoveryEngine.updateResourceMetadata(lib, resourceId, patch, nowMs))
    }
    showToast("Resource details saved")
}

fun SanctuaryViewModel.addCuratedResourceToPack(
    packId: String,
    resourceId: String,
    role: String = "secondary"
) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = ResearchDiscoveryEngine.addResourceToPack(lib, packId, resourceId, role, nowMs))
    }
    showToast("Added resource to research pack")
}

fun SanctuaryViewModel.removeCuratedResourceFromPack(packId: String, resourceId: String) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = ResearchDiscoveryEngine.removeResourceFromPack(lib, packId, resourceId, nowMs))
    }
    showToast("Removed resource from pack")
}

fun SanctuaryViewModel.linkCuratedEntityToResource(resourceId: String, link: ResourceEntityLink) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = ResearchDiscoveryEngine.linkEntityToResource(lib, resourceId, link, nowMs))
    }
    showToast("Linked ${link.label ?: link.id}")
}

fun SanctuaryViewModel.addCuratedPackOpenQuestion(packId: String, question: String) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(curatedLibrary = ResearchDiscoveryEngine.addOpenQuestionToPack(lib, packId, question, nowMs))
    }
    showToast("Added open question")
}

fun SanctuaryViewModel.updateCuratedPackClaimStatus(
    packId: String,
    claimId: String,
    status: String,
    confidenceNote: String? = null
) {
    if (isCuratedVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = CuratedResourceEngine.sanitizeCuratedLibraryState(s.curatedLibrary ?: CuratedLibraryState())
        s.copy(
            curatedLibrary = ResearchDiscoveryEngine.updatePackClaimStatus(
                lib,
                packId,
                claimId,
                status,
                confidenceNote,
                nowMs
            )
        )
    }
    showToast("Claim review status updated")
}
