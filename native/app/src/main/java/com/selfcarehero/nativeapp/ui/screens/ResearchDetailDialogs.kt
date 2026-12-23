package com.selfcarehero.nativeapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.domain.CuratedResourceEngine
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.ResearchDiscoveryEngine
import com.selfcarehero.nativeapp.domain.ResearchPack
import com.selfcarehero.nativeapp.domain.ResourceEntityLink
import com.selfcarehero.nativeapp.domain.ResourceMetadataPatch
import com.selfcarehero.nativeapp.domain.SafeExternalLinkPolicy
import com.selfcarehero.nativeapp.domain.WholeLifeDomainCatalog
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.acceptCuratedClassification
import com.selfcarehero.nativeapp.ui.addCuratedPackOpenQuestion
import com.selfcarehero.nativeapp.ui.addCuratedResourceToPack
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.linkCuratedEntityToResource
import com.selfcarehero.nativeapp.ui.markCuratedSourceStatus
import com.selfcarehero.nativeapp.ui.openCuratedResourceDetail
import com.selfcarehero.nativeapp.ui.openResearchPackDetail
import com.selfcarehero.nativeapp.ui.rejectCuratedClassification
import com.selfcarehero.nativeapp.ui.removeCuratedResourceFromPack
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.unlinkCuratedEntity
import com.selfcarehero.nativeapp.ui.updateCuratedPackClaimStatus
import com.selfcarehero.nativeapp.ui.updateCuratedResourceMetadata

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CuratedResourceDetailDialog(
    resource: CuratedResourceRecord,
    viewModel: SanctuaryViewModel,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val appState by viewModel.appState.collectAsState()
    val packs = appState.curatedLibrary?.researchPacks.orEmpty().filterNot { it.archived }
    val integrity = ResearchDiscoveryEngine.buildResourceIntegritySummary(resource, packs)

    var editing by rememberSaveable(resource.id) { mutableStateOf(false) }
    var titleDraft by rememberSaveable(resource.id) { mutableStateOf(resource.title) }
    var authorDraft by rememberSaveable(resource.id) { mutableStateOf(resource.author.orEmpty()) }
    var publisherDraft by rememberSaveable(resource.id) { mutableStateOf(resource.publisher.orEmpty()) }
    var dateDraft by rememberSaveable(resource.id) { mutableStateOf(resource.publishedDate.orEmpty()) }
    var descDraft by rememberSaveable(resource.id) { mutableStateOf(resource.description.orEmpty()) }
    var noteDraft by rememberSaveable(resource.id) { mutableStateOf(resource.userNotes) }
    var showPrivateNotes by rememberSaveable(resource.id) { mutableStateOf(false) }
    var citationStyle by rememberSaveable(resource.id) { mutableStateOf("plain") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 12.dp, vertical = 20.dp)
                .imePadding(),
            shape = RoundedCornerShape(18.dp),
            color = style.surface,
            border = BorderStroke(1.dp, style.line)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header") {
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
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CairnTagBadge(text = resource.kind.replace('_', ' '), isEmber = true)
                                CairnTagBadge(text = resource.provenance.replace('_', ' '))
                                if (integrity.isBrokenLink) {
                                    CairnTagBadge(text = "Broken Link", isEmber = true)
                                }
                            }
                            Text(
                                text = resource.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            val meta = listOfNotNull(
                                resource.author?.takeIf { it.isNotBlank() },
                                resource.publisher?.takeIf { it.isNotBlank() },
                                integrity.publishedDate?.let { "Published $it" },
                                integrity.accessedDate?.let { "Accessed $it" }
                            ).joinToString(" · ")
                            Text(
                                text = meta.ifBlank { "No author/publisher/date recorded yet" },
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Close", color = style.emberText)
                        }
                    }
                }

                if (integrity.missingMetadata.isNotEmpty()) {
                    item(key = "missing_meta") {
                        CairnSunkenBox {
                            Text(
                                text = "Missing metadata: ${integrity.missingMetadata.joinToString(", ")}. Absent fields stay blank rather than fabricated.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                    }
                }

                item(key = "actions") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val safeUrl = resource.canonicalUrl ?: resource.sourceUrl
                        if (!safeUrl.isNullOrBlank()) {
                            CairnPrimaryButton(
                                onClick = {
                                    if (!SafeExternalLinkPolicy.openSafeHttpUrl(context, safeUrl)) {
                                        Toast.makeText(context, "Unable to open URL safely.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Text("Open Original")
                            }
                        }
                        CairnSecondaryButton(onClick = { editing = !editing }) {
                            Text(if (editing) "Cancel Edit" else "Edit Metadata")
                        }
                        CairnSecondaryButton(
                            onClick = {
                                val next = if (integrity.isBrokenLink) "unverified" else "broken_link"
                                viewModel.markCuratedSourceStatus(resource.id, next)
                            }
                        ) {
                            Text(if (integrity.isBrokenLink) "Clear Broken" else "Mark Broken")
                        }
                    }
                }

                item(key = "status_chips") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("queued", "reading", "paused", "completed").forEach { st ->
                            CairnSelectChip(
                                label = st.replaceFirstChar { it.uppercase() },
                                selected = resource.status == st,
                                onClick = {
                                    viewModel.updateCuratedResourceMetadata(
                                        resource.id,
                                        ResourceMetadataPatch(
                                            status = st,
                                            inStudyQueue = st == "queued" || st == "reading"
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                if (editing) {
                    item(key = "edit_form") {
                        CairnSunkenBox {
                            OutlinedTextField(
                                value = titleDraft,
                                onValueChange = { titleDraft = it },
                                label = { Text("Title") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = authorDraft,
                                onValueChange = { authorDraft = it },
                                label = { Text("Author (optional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = publisherDraft,
                                onValueChange = { publisherDraft = it },
                                label = { Text("Publisher (optional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = dateDraft,
                                onValueChange = { dateDraft = it },
                                label = { Text("Published Date (optional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = descDraft,
                                onValueChange = { descDraft = it },
                                label = { Text("Source description") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            CairnPrimaryButton(
                                onClick = {
                                    viewModel.updateCuratedResourceMetadata(
                                        resource.id,
                                        ResourceMetadataPatch(
                                            title = titleDraft,
                                            updateAuthor = true,
                                            author = authorDraft,
                                            updatePublisher = true,
                                            publisher = publisherDraft,
                                            updatePublishedDate = true,
                                            publishedDate = dateDraft,
                                            updateDescription = true,
                                            description = descDraft
                                        )
                                    )
                                    editing = false
                                }
                            ) {
                                Text("Save Metadata")
                            }
                        }
                    }
                }

                item(key = "source_block") {
                    CairnSunkenBox {
                        Text(
                            text = "SOURCE TEXT & FILE (Original / Extracted)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = resource.description?.takeIf { it.isNotBlank() } ?: "No source excerpt captured.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        resource.extraMetadata["attachmentRef"]?.let { fileRef ->
                            Text(
                                text = "File: $fileRef",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text3
                            )
                        }
                    }
                }

                resource.generatedSummary?.takeIf { it.isGenerated && it.text.isNotBlank() }?.let { gen ->
                    item(key = "generated_block") {
                        CairnSunkenBox {
                            Text(
                                text = "AI-GENERATED SUMMARY (Not Authoritative Evidence · ${gen.modelOrOrigin})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                            Text(
                                text = gen.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                    }
                }

                resource.classification?.let { cls ->
                    item(key = "classification_block") {
                        CairnSunkenBox {
                            Text(
                                text = "INFERRED SUGGESTION (${cls.status.replace('_', ' ')} · ${(cls.confidence * 100).toInt()}% · ${cls.origin})",
                                style = MaterialTheme.typography.labelSmall,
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
                                    color = style.text3
                                )
                            }
                            if (cls.status == "needs_review" || cls.status == "auto_applied") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.acceptCuratedClassification(resource.id) }
                                    ) {
                                        Text("Accept")
                                    }
                                    CairnSecondaryButton(
                                        onClick = { viewModel.rejectCuratedClassification(resource.id) }
                                    ) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "notes_block") {
                    CairnSunkenBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "USER NOTES (Private)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            TextButton(
                                onClick = { showPrivateNotes = !showPrivateNotes },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    if (showPrivateNotes) "Hide" else if (integrity.hasUserNotes) "Reveal / Edit" else "Add Note",
                                    color = style.emberText
                                )
                            }
                        }
                        if (showPrivateNotes) {
                            OutlinedTextField(
                                value = noteDraft,
                                onValueChange = { noteDraft = it },
                                label = { Text("Your notes") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            CairnPrimaryButton(
                                onClick = {
                                    viewModel.updateCuratedResourceMetadata(
                                        resource.id,
                                        ResourceMetadataPatch(userNotes = noteDraft)
                                    )
                                }
                            ) {
                                Text("Save Note")
                            }
                        } else {
                            Text(
                                text = if (integrity.hasUserNotes) {
                                    "Private notes stay hidden in Learn summaries until revealed."
                                } else {
                                    "No user notes yet."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                    }
                }

                item(key = "links_block") {
                    CairnSunkenBox {
                        Text(
                            text = "Linked Domains & Goals (${resource.linkedEntities.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        if (resource.linkedEntities.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                resource.linkedEntities.forEach { lnk ->
                                    CairnSelectChip(
                                        label = "${lnk.label ?: lnk.id} ×",
                                        selected = false,
                                        onClick = { viewModel.unlinkCuratedEntity(resource.id, lnk.type, lnk.id) }
                                    )
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WholeLifeDomainCatalog.DOMAINS.take(6).forEach { dom ->
                                val already = resource.linkedEntities.any { it.type == "domain" && it.id == dom.id }
                                if (!already) {
                                    CairnSelectChip(
                                        label = "+ ${dom.shortTitle}",
                                        selected = false,
                                        onClick = {
                                            viewModel.linkCuratedEntityToResource(
                                                resource.id,
                                                ResourceEntityLink(type = "domain", id = dom.id, label = dom.shortTitle)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (packs.isNotEmpty()) {
                    item(key = "pack_membership") {
                        CairnSunkenBox {
                            Text(
                                text = "Research Pack Membership (${integrity.memberPackIds.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                packs.forEach { p ->
                                    val member = integrity.memberPackIds.contains(p.id)
                                    CairnSelectChip(
                                        label = if (member) "${p.title} ✓" else "+ ${p.title}",
                                        selected = member,
                                        onClick = {
                                            if (member) {
                                                viewModel.removeCuratedResourceFromPack(p.id, resource.id)
                                            } else {
                                                viewModel.addCuratedResourceToPack(p.id, resource.id)
                                            }
                                        }
                                    )
                                }
                            }
                            if (integrity.memberPackIds.isNotEmpty()) {
                                CairnSecondaryButton(
                                    onClick = { viewModel.openResearchPackDetail(integrity.memberPackIds.first()) }
                                ) {
                                    Text("Inspect Linked Pack")
                                }
                            }
                        }
                    }
                }

                item(key = "citation_block") {
                    val formatted = CuratedResourceEngine.formatCitation(resource, citationStyle)
                    CairnSunkenBox {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("plain" to "Plain", "apa_like" to "APA", "bibtex" to "BibTeX").forEach { (id, lbl) ->
                                CairnSelectChip(
                                    label = lbl,
                                    selected = citationStyle == id,
                                    onClick = { citationStyle = id }
                                )
                            }
                        }
                        Text(
                            text = formatted,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text
                        )
                        CairnSecondaryButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(formatted))
                                viewModel.showToast("Citation copied")
                            }
                        ) {
                            Text("Copy Citation")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResearchPackDetailDialog(
    pack: ResearchPack,
    viewModel: SanctuaryViewModel,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val resources = appState.curatedLibrary?.resources.orEmpty()
    val resourcesById = resources.associateBy { it.id }
    val audit = ResearchDiscoveryEngine.buildPackAuditSummary(pack, resourcesById)
    var newQuestion by rememberSaveable(pack.id) { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 12.dp, vertical = 20.dp)
                .imePadding(),
            shape = RoundedCornerShape(18.dp),
            color = style.surface,
            border = BorderStroke(1.dp, style.line)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "pack_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CairnTagBadge(text = "Research Pack Audit", isEmber = true)
                            Text(
                                text = pack.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            if (pack.researchQuestion.isNotBlank()) {
                                Text(
                                    text = pack.researchQuestion,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                        }
                        TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Close", color = style.emberText)
                        }
                    }
                }

                item(key = "audit_badges") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CairnTagBadge(text = "${pack.references.size} sources")
                        CairnTagBadge(text = "${audit.supportedCount} supported")
                        if (audit.contradictoryCount > 0) {
                            CairnTagBadge(text = "${audit.contradictoryCount} contradictory", isEmber = true)
                        }
                        if (audit.uncertainCount > 0 || audit.unsupportedClaimsCount > 0) {
                            CairnTagBadge(
                                text = "${audit.uncertainCount} uncertain · ${audit.unsupportedClaimsCount} unsupported",
                                isEmber = true
                            )
                        }
                        if (audit.brokenSourceCount > 0) {
                            CairnTagBadge(text = "${audit.brokenSourceCount} broken", isEmber = true)
                        }
                    }
                }

                if (pack.synthesis.sourceFacts.isNotBlank() || pack.synthesis.interpretation.isNotBlank()) {
                    item(key = "synthesis") {
                        CairnSunkenBox {
                            Text(
                                text = if (audit.hasGeneratedSynthesis) {
                                    "GENERATED SYNTHESIS (Not Authoritative Evidence)"
                                } else {
                                    "SOURCE FACTS & INTERPRETATION"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (audit.hasGeneratedSynthesis) style.emberText else style.text
                            )
                            if (pack.synthesis.sourceFacts.isNotBlank()) {
                                Text(
                                    text = pack.synthesis.sourceFacts,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text2
                                )
                            }
                            if (pack.synthesis.interpretation.isNotBlank()) {
                                Text(
                                    text = "Interpretation: ${pack.synthesis.interpretation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text
                                )
                            }
                        }
                    }
                }

                item(key = "claims_heading") {
                    Text(
                        text = "Claims & Findings (${pack.claims.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }

                pack.claims.forEach { claim ->
                    item(key = "claim_${claim.id}") {
                        CairnSunkenBox {
                            Text(
                                text = claim.statement,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = style.text
                            )
                            Text(
                                text = "Strength: ${claim.evidenceStrength} · Refs: ${claim.referenceIds.size}${if (claim.referenceIds.isEmpty()) " (insufficient support)" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text3
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("supported", "uncertain", "contradictory", "open_question").forEach { st ->
                                    CairnSelectChip(
                                        label = st.replace('_', ' '),
                                        selected = claim.status == st,
                                        onClick = {
                                            viewModel.updateCuratedPackClaimStatus(pack.id, claim.id, st)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "open_questions") {
                    CairnSunkenBox {
                        Text(
                            text = "Open Questions (${pack.synthesis.openQuestions.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        pack.synthesis.openQuestions.forEach { q ->
                            Text(text = "? $q", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                        OutlinedTextField(
                            value = newQuestion,
                            onValueChange = { newQuestion = it },
                            label = { Text("Add open question") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        CairnPrimaryButton(
                            onClick = {
                                if (newQuestion.isNotBlank()) {
                                    viewModel.addCuratedPackOpenQuestion(pack.id, newQuestion)
                                    newQuestion = ""
                                }
                            }
                        ) {
                            Text("Add Question")
                        }
                    }
                }

                item(key = "sources_heading") {
                    Text(
                        text = "Sources (${pack.references.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }

                pack.references.forEach { ref ->
                    item(key = "ref_${ref.id}") {
                        val res = resourcesById[ref.resourceId]
                        CairnSunkenBox {
                            Text(
                                text = res?.title ?: ref.citationText ?: ref.resourceId,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "Role: ${ref.role}${if (res?.verificationStatus == "broken_link") " · broken link" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text3
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (res != null) {
                                    CairnSecondaryButton(
                                        onClick = { viewModel.openCuratedResourceDetail(res.id) }
                                    ) {
                                        Text("Inspect Source")
                                    }
                                }
                                CairnSecondaryButton(
                                    onClick = { viewModel.removeCuratedResourceFromPack(pack.id, ref.resourceId) }
                                ) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
