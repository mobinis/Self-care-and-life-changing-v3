package com.selfcarehero.nativeapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.CaptureClass
import com.selfcarehero.nativeapp.domain.CaptureRecord
import com.selfcarehero.nativeapp.domain.CaptureStatus
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.EnglishFlagshipCurriculumCatalog
import com.selfcarehero.nativeapp.domain.ResearchDiscoveryEngine
import com.selfcarehero.nativeapp.domain.ResearchDiscoveryFilters
import com.selfcarehero.nativeapp.domain.SafeExternalLinkPolicy
import com.selfcarehero.nativeapp.domain.VaultResourceStatusFilter
import com.selfcarehero.nativeapp.domain.VaultResourceType
import com.selfcarehero.nativeapp.domain.VaultSavedResourceItem
import com.selfcarehero.nativeapp.domain.VaultSection
import com.selfcarehero.nativeapp.domain.VaultWorkspaceEngine
import com.selfcarehero.nativeapp.domain.VaultWorkspaceSnapshot
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.openCuratedResourceDetail
import com.selfcarehero.nativeapp.ui.openResearchPackDetail
import com.selfcarehero.nativeapp.ui.reclassifyPendingCuratedResources
import com.selfcarehero.nativeapp.ui.restoreDeletedCuratedResource
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEmptyState
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSearchField
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.vaultOverviewSection(
    snapshot: VaultWorkspaceSnapshot,
    onSelectSection: (VaultSection) -> Unit,
    onOpenFieldbook: (String?) -> Unit,
    onLockNow: () -> Unit,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit,
    onOpenCapture: () -> Unit = {}
) {
    val privacy = snapshot.privacy
    val knowledge = snapshot.knowledge
    val records = snapshot.records
    val structure = snapshot.structure

    // Quick orientation stat row (zero private journal text or mood values)
    item(key = "vault_overview_stats") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnStatPill(
                label = "Journal",
                value = if (privacy.isJournalLocked) "Locked" else "${privacy.safeJournalTotalCount ?: 0}",
                categoryKey = "rest",
                icon = if (privacy.isJournalLocked) CairnIcons.Lock else CairnIcons.FileText,
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Notes",
                value = "${knowledge.fieldbookActiveCount + knowledge.learnedTotalCount}",
                categoryKey = "learning",
                icon = CairnIcons.BookOpen,
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Records",
                value = "${records.lifeAtlasSummary.totalActive}",
                categoryKey = "deep-work",
                icon = CairnIcons.FolderOpen,
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Nodes",
                value = "${structure.stats.activeNodeCount}",
                categoryKey = "systems",
                icon = CairnIcons.Layers,
                modifier = Modifier.weight(1f)
            )
        }
    }

    // A0. Capture Inbox — durable global capture triage entry
    item(key = "vault_overview_inbox") {
        val style = LocalSanctuaryStyle.current
        val inbox = snapshot.inbox
        CairnCard(borderColor = style.categoryPalette("systems").border) {
            CairnSectionTitle(
                title = "Capture Inbox",
                subtitle = "Auto-saved quick captures waiting for triage",
                categoryKey = "systems",
                icon = CairnIcons.Inbox,
                badgeText = "${inbox.counts.inbox} open"
            )
            if (inbox.counts.total == 0) {
                Text(
                    text = "Inbox is clear. Capture a thought from anywhere with Quick Add and sort it later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnTagBadge(text = "${inbox.counts.inbox} Inbox", isEmber = inbox.counts.inbox > 0)
                    if (inbox.counts.archived > 0) CairnTagBadge(text = "${inbox.counts.archived} Archived")
                    if (inbox.counts.converted > 0) CairnTagBadge(text = "${inbox.counts.converted} Converted")
                    if (inbox.counts.trashed > 0) CairnTagBadge(text = "${inbox.counts.trashed} Trash")
                }
                val latest = inbox.inboxItems.firstOrNull()
                if (latest != null) {
                    CairnSunkenBox {
                        Text(
                            text = latest.text.replace('\n', ' ').take(120),
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = { onSelectSection(VaultSection.INBOX) }) {
                    Text("Open Inbox")
                }
                CairnSecondaryButton(onClick = onOpenCapture) {
                    Text("Quick Capture")
                }
            }
        }
    }

    // A. Journal & Reflections — exact title contract preserved for Robolectric & instrumentation tests
    item(key = "vault_overview_journal") {
        val style = LocalSanctuaryStyle.current
        val restPal = style.categoryPalette("rest")
        CairnCard(borderColor = restPal.border) {
            CairnSectionTitle(
                title = "Journal & Reflections",
                subtitle = "Private daily logs, mood check-ins & weekly reviews",
                categoryKey = "rest",
                icon = if (privacy.isJournalLocked) CairnIcons.Lock else CairnIcons.FileText,
                badgeText = when {
                    privacy.isJournalLocked -> "Protected"
                    privacy.pinLockEnabled -> "Unlocked"
                    else -> "Local"
                }
            )
            CairnSunkenBox {
                if (privacy.isJournalLocked) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = CairnIcons.Lock,
                            contentDescription = null,
                            tint = style.text2,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Protected by App Lock. Entry titles, text, tags, moods, and counts are hidden here.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                } else {
                    val total = privacy.safeJournalTotalCount ?: 0
                    val todayCount = privacy.safeJournalTodayCount ?: 0
                    val reviewsText = if (privacy.isReviewsLocked) {
                        "Weekly reviews: Locked"
                    } else {
                        "Weekly reviews: ${privacy.safeWeeklyReviewsCount ?: 0}"
                    }
                    Text(
                        text = "$total reflection record(s) stored privately on this device · $todayCount today · $reviewsText.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text
                    )
                    Text(
                        text = "Private entries open inside the dedicated Journal workspace — never previewed here.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = { onNavigate(SanctuaryRoute.REFLECT) }) {
                    Text(if (privacy.isJournalLocked) "Unlock & Open Journal" else "Open Journal & Reflect")
                }
                CairnSecondaryButton(onClick = { onSelectSection(VaultSection.JOURNAL) }) {
                    Text("Privacy & Details")
                }
                if (privacy.pinLockEnabled && privacy.isUnlocked) {
                    CairnSecondaryButton(onClick = onLockNow) {
                        Text("Lock Now")
                    }
                }
            }
        }
    }

    // B. Notes & Knowledge (clearly separated from private journal)
    item(key = "vault_overview_knowledge") {
        val style = LocalSanctuaryStyle.current
        val learnPal = style.categoryPalette("learning")
        CairnCard(borderColor = learnPal.border) {
            CairnSectionTitle(
                title = "Notes & Knowledge",
                subtitle = "Reusable Fieldbook guides, Things I Learned, concepts, quotes & playbooks",
                categoryKey = "learning",
                icon = CairnIcons.BookOpen,
                badgeText = "${knowledge.fieldbookActiveCount + knowledge.learnedTotalCount} items"
            )
            Text(
                text = "Separate from your private journal: keep reusable playbooks, references, and insights you want to revisit across Cairn.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnTagBadge(text = "${knowledge.fieldbookActiveCount} Fieldbook Guides")
                CairnTagBadge(text = "${knowledge.learnedTotalCount} Things Learned")
                if (knowledge.bookQuotesCount > 0) {
                    CairnTagBadge(text = "${knowledge.bookQuotesCount} Book Quotes")
                }
                if (knowledge.explorationsCount > 0) {
                    CairnTagBadge(text = "${knowledge.explorationsCount} Explorations")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = { onOpenFieldbook(null) }) {
                    Text("Open Fieldbook")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.THINGS_LEARNED) }) {
                    Text("Things I Learned")
                }
                CairnSecondaryButton(onClick = { onSelectSection(VaultSection.KNOWLEDGE) }) {
                    Text("Browse Notes")
                }
            }
        }
    }

    // C, D, E grouped cleanly as distinct destination cards (not a flat identical list)
    item(key = "vault_overview_records_structure_resources") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VaultDestinationCard(
                title = "Life Records (Life Atlas)",
                subtitle = if (records.populatedRealms.isNotEmpty()) {
                    "${records.lifeAtlasSummary.totalActive} active records across ${records.populatedRealms.size} populated realm(s) · ${records.totalLogsCount} log(s)"
                } else {
                    "Important info, inventories, personal records & tracked metrics"
                },
                badge = "${records.lifeAtlasSummary.totalActive} active",
                icon = CairnIcons.FolderOpen,
                categoryKey = "deep-work",
                primaryLabel = "Open Life Atlas",
                onPrimary = { onNavigateGrowth(GrowthHub.LIFE_ATLAS) },
                secondaryLabel = "View Summary",
                onSecondary = { onSelectSection(VaultSection.RECORDS) }
            )
            VaultDestinationCard(
                title = "Mind Map & Knowledge Structure",
                subtitle = if (structure.stats.activeNodeCount > 0) {
                    "${structure.stats.rootCount} root(s) · ${structure.stats.activeNodeCount} nodes · ${structure.relationshipCount} relationship link(s)"
                } else {
                    "Hierarchical pillars, habits & connected concept relationships"
                },
                badge = "${structure.stats.activeNodeCount} nodes",
                icon = CairnIcons.Layers,
                categoryKey = "systems",
                primaryLabel = "Open Mind Map",
                onPrimary = { onNavigateGrowth(GrowthHub.MINDMAP) },
                secondaryLabel = "View Structure",
                onSecondary = { onSelectSection(VaultSection.STRUCTURE) }
            )
            VaultDestinationCard(
                title = "Saved Resources",
                subtitle = "Same canonical books, courses, .clx packs, videos & links discovered in Learn (zero duplicate store)",
                badge = "${snapshot.resources.size} saved",
                icon = CairnIcons.Globe,
                categoryKey = "joy",
                primaryLabel = "Browse Resources",
                onPrimary = { onSelectSection(VaultSection.RESOURCES) },
                secondaryLabel = "Manage Library",
                onSecondary = { onNavigateGrowth(GrowthHub.LIBRARY) }
            )
        }
    }

    // Privacy, calm tool & backup links
    item(key = "vault_overview_footer") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.line) {
            Text(
                text = "Local-First Storage & Backup",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            Text(
                text = "Your journal, Fieldbook, Life Atlas, Mind Map, and saved resources remain on this device unless you explicitly export an encrypted backup.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.URGE) }) {
                    Text(if (privacy.isUrgesLocked) "Urge Reset (Locked)" else "Urge Surfing Reset")
                }
                CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.SETTINGS) }) {
                    Text("Backup & Lock Settings")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.vaultInboxSection(
    snapshot: VaultWorkspaceSnapshot,
    selectedStatus: CaptureStatus,
    onSelectStatus: (CaptureStatus) -> Unit,
    onOpenCapture: () -> Unit,
    onConvertToTask: (String) -> Unit,
    onConvertToGoal: (String) -> Unit,
    onConvertToNote: (String) -> Unit,
    onArchive: (String) -> Unit,
    onTrash: (String) -> Unit,
    onRestore: (String) -> Unit,
    onDeletePermanently: (String) -> Unit
) {
    val inbox = snapshot.inbox
    val counts = inbox.counts
    val visible = inbox.itemsFor(selectedStatus)

    item(key = "vault_inbox_header") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.categoryPalette("systems").border) {
            CairnSectionTitle(
                title = "Capture Inbox",
                subtitle = "Durable local inbox — auto-saved, classified when ready, and linked to canonical records",
                categoryKey = "systems",
                icon = CairnIcons.Inbox,
                badgeText = "${counts.inbox} open"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CaptureStatus.entries.forEach { status ->
                    val count = when (status) {
                        CaptureStatus.INBOX -> counts.inbox
                        CaptureStatus.ARCHIVED -> counts.archived
                        CaptureStatus.CONVERTED -> counts.converted
                        CaptureStatus.TRASHED -> counts.trashed
                    }
                    CairnSelectChip(
                        label = "${status.label} ($count)",
                        selected = selectedStatus == status,
                        onClick = { onSelectStatus(status) },
                        isEmberHighlight = selectedStatus == status
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = onOpenCapture) {
                    Text("Quick Capture")
                }
            }
        }
    }

    if (visible.isEmpty()) {
        item(key = "vault_inbox_empty_${selectedStatus.id}") {
            when (selectedStatus) {
                CaptureStatus.INBOX -> CairnEmptyState(
                    title = "Inbox is clear",
                    message = "Capture anything from Quick Add. Every capture stays on this device until you turn it into a task, goal, or note.",
                    icon = CairnIcons.Inbox,
                    categoryKey = "systems",
                    action = {
                        CairnPrimaryButton(onClick = onOpenCapture) {
                            Text("Quick Capture")
                        }
                    }
                )
                CaptureStatus.ARCHIVED -> CairnEmptyState(
                    title = "Nothing archived yet",
                    message = "Archived captures stay available here without cluttering your Inbox. Restore one anytime.",
                    icon = CairnIcons.Archive,
                    categoryKey = "systems"
                )
                CaptureStatus.CONVERTED -> CairnEmptyState(
                    title = "No converted captures yet",
                    message = "When you turn a capture into a task, goal, or note, its original text and destination stay linked here as history.",
                    icon = CairnIcons.CheckCircle2,
                    categoryKey = "systems"
                )
                CaptureStatus.TRASHED -> CairnEmptyState(
                    title = "Trash is empty",
                    message = "Moved captures wait here so you can restore them or delete them permanently.",
                    icon = CairnIcons.Trash2,
                    categoryKey = "systems"
                )
            }
        }
    } else {
        items(visible, key = { "capture_${it.id}" }) { capture ->
            CaptureInboxCard(
                capture = capture,
                onConvertToTask = onConvertToTask,
                onConvertToGoal = onConvertToGoal,
                onConvertToNote = onConvertToNote,
                onArchive = onArchive,
                onTrash = onTrash,
                onRestore = onRestore,
                onDeletePermanently = onDeletePermanently
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaptureInboxCard(
    capture: CaptureRecord,
    onConvertToTask: (String) -> Unit,
    onConvertToGoal: (String) -> Unit,
    onConvertToNote: (String) -> Unit,
    onArchive: (String) -> Unit,
    onTrash: (String) -> Unit,
    onRestore: (String) -> Unit,
    onDeletePermanently: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val status = CaptureStatus.fromId(capture.status)
    val cls = CaptureClass.fromId(capture.kindHint)
    val meta = buildList {
        add(cls.label)
        add(capture.createdDateStr.takeIf { it.isNotBlank() } ?: "Saved locally")
    }.joinToString(" · ")

    CairnCard(borderColor = style.categoryPalette("systems").border) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = capture.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.text
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text3
                )
            }
            CairnTagBadge(
                text = status.label,
                isEmber = status == CaptureStatus.INBOX
            )
        }

        when (status) {
            CaptureStatus.INBOX -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(onClick = { onConvertToTask(capture.id) }) {
                        Text("Make Task")
                    }
                    CairnSecondaryButton(onClick = { onConvertToGoal(capture.id) }) {
                        Text("Make Goal")
                    }
                    CairnSecondaryButton(onClick = { onConvertToNote(capture.id) }) {
                        Text("Make Note")
                    }
                    CairnSecondaryButton(onClick = { onArchive(capture.id) }) {
                        Text("Archive")
                    }
                    CairnSecondaryButton(onClick = { onTrash(capture.id) }) {
                        Text("Trash")
                    }
                }
            }
            CaptureStatus.ARCHIVED -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(onClick = { onRestore(capture.id) }) {
                        Text("Restore to Inbox")
                    }
                    CairnSecondaryButton(onClick = { onTrash(capture.id) }) {
                        Text("Trash")
                    }
                }
            }
            CaptureStatus.TRASHED -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(onClick = { onRestore(capture.id) }) {
                        Text("Restore")
                    }
                    CairnSecondaryButton(onClick = { onDeletePermanently(capture.id) }) {
                        Text("Delete forever")
                    }
                }
            }
            CaptureStatus.CONVERTED -> {
                val target = capture.convertedKind.orEmpty().replaceFirstChar { it.uppercase() }.ifBlank { "record" }
                Text(
                    text = "Converted to $target. Original text stays here as history.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.vaultJournalSection(
    snapshot: VaultWorkspaceSnapshot,
    onLockNow: () -> Unit,
    onNavigate: (SanctuaryRoute) -> Unit
) {
    val privacy = snapshot.privacy
    item(key = "vault_journal_privacy_status") {
        val style = LocalSanctuaryStyle.current
        val restPal = style.categoryPalette("rest")
        CairnCard(borderColor = restPal.border) {
            CairnSectionTitle(
                title = "Journal & Reflections",
                subtitle = "Protected pathway into Cairn's existing Reflect & Journal editor",
                categoryKey = "rest",
                icon = if (privacy.isJournalLocked) CairnIcons.Lock else CairnIcons.ShieldCheck,
                badgeText = if (privacy.pinLockEnabled) "App Lock ON" else "App Lock OFF"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnTagBadge(
                    text = "Journal: ${if (privacy.isJournalLocked) "Locked" else if (privacy.pinLockEnabled) "Unlocked" else "Open"}",
                    isEmber = privacy.isJournalLocked
                )
                CairnTagBadge(
                    text = "Reviews: ${if (privacy.isReviewsLocked) "Locked" else if (privacy.pinLockEnabled) "Unlocked" else "Open"}",
                    isEmber = privacy.isReviewsLocked
                )
                CairnTagBadge(
                    text = "Urges: ${if (privacy.isUrgesLocked) "Locked" else if (privacy.pinLockEnabled) "Unlocked" else "Open"}",
                    isEmber = privacy.isUrgesLocked
                )
                CairnTagBadge(
                    text = "Biometric: ${if (privacy.biometricEnabled) "Enabled" else "Off"}"
                )
            }
            CairnSunkenBox {
                Text(
                    text = "Privacy guarantee: Vault never displays journal titles, body text, tags, mood values, or weekly review prose. All reading and writing happens through the existing locked Reflect screen.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
            if (!privacy.isJournalLocked) {
                val total = privacy.safeJournalTotalCount ?: 0
                val today = privacy.safeJournalTodayCount ?: 0
                val linked = privacy.safeJournalLinkedCount ?: 0
                val moodToday = if (privacy.hasMoodToday == true) "Logged today" else "Not logged today"
                Text(
                    text = "Safe metadata: $total active entry(s) · $today today · $linked linked to entities · Mood check-in: $moodToday.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
            } else {
                Text(
                    text = "Metadata and previews are withheld while your Journal lock is engaged.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = { onNavigate(SanctuaryRoute.REFLECT) }) {
                    Text(if (privacy.isJournalLocked) "Unlock & Open Journal" else "Open Journal & Reflect")
                }
                if (privacy.pinLockEnabled && privacy.isUnlocked) {
                    CairnSecondaryButton(onClick = onLockNow) {
                        Text("Lock Session Now")
                    }
                }
                CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.SETTINGS) }) {
                    Text("Configure Lock & Backup")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.vaultKnowledgeSection(
    snapshot: VaultWorkspaceSnapshot,
    onOpenFieldbook: (String?) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val knowledge = snapshot.knowledge

    item(key = "vault_knowledge_distinction") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.lineStrong) {
            CairnSectionTitle(
                title = "Notes & Knowledge",
                subtitle = "Reusable guides, concepts, quotes, playbooks & insights",
                categoryKey = "learning",
                icon = CairnIcons.BookOpen
            )
            CairnSunkenBox {
                Text(
                    text = "Journal vs. Knowledge: Use Journal for private dated experiences and moods. Use Fieldbook and Things I Learned for durable, reusable notes, playbooks, and insights.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnTagBadge(text = "${knowledge.fieldbookActiveCount} active guides")
                if (knowledge.fieldbookArchivedCount > 0) {
                    CairnTagBadge(text = "${knowledge.fieldbookArchivedCount} archived")
                }
                CairnTagBadge(text = "${knowledge.fieldbookCollectionCount} collections")
                CairnTagBadge(text = "${knowledge.learnedTotalCount} Things Learned")
                CairnTagBadge(text = "${knowledge.bookQuotesCount} book quotes")
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = { onOpenFieldbook(null) }) {
                    Text("Open Fieldbook")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.THINGS_LEARNED) }) {
                    Text("Things I Learned")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.EXPLORATION) }) {
                    Text("Explorations")
                }
            }
        }
    }

    if (knowledge.learnedBySource.isNotEmpty()) {
        item(key = "vault_knowledge_sources") {
            val style = LocalSanctuaryStyle.current
            CairnCard {
                Text(
                    text = "Saved Insights by Origin",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    knowledge.learnedBySource.forEach { (label, count) ->
                        CairnTagBadge(text = "$label: $count")
                    }
                }
            }
        }
    }

    if (!snapshot.hasAnyKnowledgeContent) {
        item(key = "vault_knowledge_empty") {
            CairnEmptyState(
                title = "No reusable notes yet",
                message = "Create a Fieldbook playbook or capture your first insight in Things I Learned to build a durable personal knowledge base.",
                icon = CairnIcons.Edit3,
                categoryKey = "learning",
                action = {
                    CairnPrimaryButton(onClick = { onOpenFieldbook(null) }) {
                        Text("Create First Guide")
                    }
                }
            )
        }
    } else {
        if (knowledge.fieldbookPreviews.isNotEmpty()) {
            item(key = "vault_fieldbook_heading") {
                VaultSubHeading("Fieldbook Guides & Playbooks")
            }
            items(knowledge.fieldbookPreviews, key = { "fb_${it.id}" }) { guide ->
                VaultCompactRow(
                    title = guide.title,
                    subtitle = "${guide.purposeLabel} · ${guide.shapeLabel}${if (guide.linkedLearnedCount > 0) " · ${guide.linkedLearnedCount} linked note(s)" else ""}",
                    badge = if (guide.pinned) "Pinned" else if (guide.isSampleStarter) "Sample" else "Guide",
                    categoryKey = "learning",
                    icon = CairnIcons.BookOpen,
                    onClick = { onOpenFieldbook(guide.id) }
                )
            }
        }
        if (knowledge.learnedPreviews.isNotEmpty()) {
            item(key = "vault_learned_heading") {
                VaultSubHeading("Things I Learned & Saved Insights")
            }
            items(knowledge.learnedPreviews, key = { "li_${it.id}" }) { item ->
                VaultCompactRow(
                    title = item.title,
                    subtitle = "${item.sourceLabel} · ${item.categoryOrDomain}",
                    badge = "Note",
                    categoryKey = "learning",
                    icon = CairnIcons.Sparkles,
                    onClick = { onNavigateGrowth(GrowthHub.THINGS_LEARNED) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.vaultRecordsSection(
    snapshot: VaultWorkspaceSnapshot,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val records = snapshot.records
    val summary = records.lifeAtlasSummary

    item(key = "vault_records_header") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.categoryPalette("deep-work").border) {
            CairnSectionTitle(
                title = "Life Records (Life Atlas)",
                subtitle = "Existing personal records, inventories, metrics & essentials",
                categoryKey = "deep-work",
                icon = CairnIcons.FolderOpen,
                badgeText = "${summary.totalActive} active"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnTagBadge(text = "${summary.dueOrOverdueCount} due")
                CairnTagBadge(text = "${summary.pinnedCount} pinned")
                CairnTagBadge(text = "${summary.essentialCount} essentials")
                CairnTagBadge(text = "${records.totalLogsCount} total logs")
                if (summary.totalArchived > 0) {
                    CairnTagBadge(text = "${summary.totalArchived} archived")
                }
            }
            CairnPrimaryButton(onClick = { onNavigateGrowth(GrowthHub.LIFE_ATLAS) }) {
                Text("Open Life Atlas")
            }
        }
    }

    if (records.populatedRealms.isEmpty()) {
        item(key = "vault_records_empty") {
            CairnEmptyState(
                title = "No Life Atlas records yet",
                message = "Add your first personal record, inventory, renewal date, or metric in Life Atlas. No categories are fabricated until you track them.",
                icon = CairnIcons.FolderOpen,
                categoryKey = "deep-work",
                action = {
                    CairnPrimaryButton(onClick = { onNavigateGrowth(GrowthHub.LIFE_ATLAS) }) {
                        Text("Open Life Atlas")
                    }
                }
            )
        }
    } else {
        item(key = "vault_records_realms_heading") {
            VaultSubHeading("Active Record Realms")
        }
        items(records.populatedRealms, key = { "realm_${it.first.id}" }) { (realm, count) ->
            VaultCompactRow(
                title = realm.label,
                subtitle = realm.subtitle,
                badge = "$count item(s)",
                categoryKey = "deep-work",
                icon = CairnIcons.Database,
                onClick = { onNavigateGrowth(GrowthHub.LIFE_ATLAS) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.vaultStructureSection(
    snapshot: VaultWorkspaceSnapshot,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val structure = snapshot.structure
    val stats = structure.stats

    item(key = "vault_structure_header") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.categoryPalette("systems").border) {
            CairnSectionTitle(
                title = "Mind Map & Knowledge Structure",
                subtitle = "Hierarchical branches, nodes & preserved cross-links",
                categoryKey = "systems",
                icon = CairnIcons.Layers,
                badgeText = "${stats.activeNodeCount} nodes"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnTagBadge(text = "${stats.rootCount} roots")
                CairnTagBadge(text = "${stats.activeNodeCount} active nodes")
                CairnTagBadge(text = "${structure.relationshipCount} relationships")
                if (stats.archivedCount > 0) {
                    CairnTagBadge(text = "${stats.archivedCount} archived")
                }
            }
            CairnPrimaryButton(onClick = { onNavigateGrowth(GrowthHub.MINDMAP) }) {
                Text("Open Mind Map Studio")
            }
        }
    }

    if (structure.rootNodes.isEmpty()) {
        item(key = "vault_structure_empty") {
            CairnEmptyState(
                title = "No Mind Map nodes yet",
                message = "Open Mind Map to create your first pillar or concept node and connect relationships.",
                icon = CairnIcons.Layers,
                categoryKey = "systems",
                action = {
                    CairnPrimaryButton(onClick = { onNavigateGrowth(GrowthHub.MINDMAP) }) {
                        Text("Open Mind Map")
                    }
                }
            )
        }
    } else {
        item(key = "vault_structure_roots_heading") {
            VaultSubHeading("Root Branches")
        }
        items(structure.rootNodes, key = { "mm_${it.id}" }) { root ->
            VaultCompactRow(
                title = "${root.emoji} ${root.label}",
                subtitle = "${root.childCount} direct child node(s) · ${root.relationshipCount} relationship link(s)",
                badge = "Branch",
                categoryKey = "systems",
                icon = CairnIcons.Layers,
                onClick = { onNavigateGrowth(GrowthHub.MINDMAP) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.vaultResourcesSection(
    snapshot: VaultWorkspaceSnapshot,
    selectedType: VaultResourceType,
    onSelectType: (VaultResourceType) -> Unit,
    resourceQuery: String = "",
    onResourceQueryChange: (String) -> Unit = {},
    selectedTopic: String? = null,
    onSelectTopic: (String?) -> Unit = {},
    selectedStatus: VaultResourceStatusFilter = VaultResourceStatusFilter.ALL,
    onSelectStatus: (VaultResourceStatusFilter) -> Unit = {},
    onOpenClxPackage: (String) -> Unit = {},
    onNavigateGrowth: (GrowthHub) -> Unit,
    onOpenResourceCapture: () -> Unit = {},
    curatedLibrary: CuratedLibraryState? = null,
    viewModel: SanctuaryViewModel? = null
) {
    val filtered = VaultWorkspaceEngine.filterResources(
        resources = snapshot.resources,
        type = selectedType,
        topic = selectedTopic,
        status = selectedStatus,
        query = resourceQuery
    )
    val qNorm = resourceQuery.trim().lowercase()
    val capturedPacks = curatedLibrary?.researchPacks.orEmpty()
        .filterNot { it.archived }
        .filter { p ->
            qNorm.isEmpty() ||
                p.title.lowercase().contains(qNorm) ||
                p.researchQuestion.lowercase().contains(qNorm) ||
                p.tags.any { it.lowercase().contains(qNorm) }
        }
    // Vault explicitly permits searching private userNotes while Learn keeps them isolated.
    val capturedResources = ResearchDiscoveryEngine.filterCuratedResources(
        resources = curatedLibrary?.resources.orEmpty(),
        packs = curatedLibrary?.researchPacks.orEmpty(),
        filters = ResearchDiscoveryFilters(query = resourceQuery),
        includeArchived = true,
        includePrivateNotes = true
    )
    val deletedCurated = curatedLibrary?.deletedArchive.orEmpty()

    item(key = "vault_resources_header") {
        val style = LocalSanctuaryStyle.current
        var moreFiltersExpanded by rememberSaveable { mutableStateOf(false) }
        val activeMoreCount = (if (selectedStatus != VaultResourceStatusFilter.ALL) 1 else 0) +
            (if (selectedTopic != null) 1 else 0)
        CairnCard(borderColor = style.categoryPalette("joy").border) {
            CairnSectionTitle(
                title = "Saved Resources",
                subtitle = "Single canonical store shared with Learn — search & filter by type, topic, or status",
                categoryKey = "joy",
                icon = CairnIcons.Globe,
                badgeText = "${filtered.size}/${snapshot.resources.size}"
            )
            CairnSearchField(
                query = resourceQuery,
                onQueryChange = onResourceQueryChange,
                placeholder = "Search saved books, courses, .clx, links…"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VaultResourceType.entries.forEach { type ->
                    CairnSelectChip(
                        label = type.label,
                        selected = selectedType == type,
                        onClick = { onSelectType(type) },
                        isEmberHighlight = selectedType == type
                    )
                }
                CairnSelectChip(
                    label = if (activeMoreCount > 0) "More filters ($activeMoreCount)" else if (moreFiltersExpanded) "Hide filters" else "More filters",
                    selected = moreFiltersExpanded || activeMoreCount > 0,
                    onClick = { moreFiltersExpanded = !moreFiltersExpanded }
                )
            }
            if (moreFiltersExpanded) {
                CairnSunkenBox {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VaultResourceStatusFilter.entries.forEach { status ->
                            CairnSelectChip(
                                label = status.label,
                                selected = selectedStatus == status,
                                onClick = { onSelectStatus(status) }
                            )
                        }
                    }
                    if (snapshot.availableResourceTopics.size > 1) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CairnSelectChip(
                                label = "All Topics",
                                selected = selectedTopic == null,
                                onClick = { onSelectTopic(null) }
                            )
                            snapshot.availableResourceTopics.take(8).forEach { topic ->
                                CairnSelectChip(
                                    label = topic,
                                    selected = selectedTopic.equals(topic, ignoreCase = true),
                                    onClick = {
                                        onSelectTopic(if (selectedTopic.equals(topic, ignoreCase = true)) null else topic)
                                    }
                                )
                            }
                        }
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = onOpenResourceCapture) {
                    Text("Add / Import Resource")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.LIBRARY) }) {
                    Text("Manage Library")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.EXPLORATION) }) {
                    Text("Explorations")
                }
            }
        }
    }

    if (capturedPacks.isNotEmpty() && viewModel != null) {
        item(key = "vault_curated_packs_heading") {
            VaultSubHeading("Research Packs (${capturedPacks.size})")
        }
        items(capturedPacks, key = { "vault_pack_${it.id}" }) { pack ->
            CuratedResearchPackSummaryCard(
                pack = pack,
                resources = curatedLibrary?.resources.orEmpty(),
                onShowToast = { msg -> viewModel.showToast(msg) },
                onInspect = { viewModel.openResearchPackDetail(pack.id) }
            )
        }
    }

    if (capturedResources.isNotEmpty() && viewModel != null) {
        val reviewPendingCount = capturedResources.count { it.classification?.status == "needs_review" }
        item(key = "vault_curated_res_heading") {
            val style = LocalSanctuaryStyle.current
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                VaultSubHeading(
                    "Captured & Imported Resources (${capturedResources.size}${if (reviewPendingCount > 0) " · $reviewPendingCount needs review" else ""})"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = { viewModel.reclassifyPendingCuratedResources() }
                    ) {
                        Text("Reclassify Pending", color = style.text)
                    }
                }
            }
        }
        items(capturedResources, key = { "vault_curated_${it.id}" }) { rec ->
            CuratedCapturedResourceCard(
                record = rec,
                viewModel = viewModel,
                onInspect = { viewModel.openCuratedResourceDetail(rec.id) }
            )
        }
    }

    if (deletedCurated.isNotEmpty() && viewModel != null) {
        item(key = "vault_curated_deleted_restore") {
            val style = LocalSanctuaryStyle.current
            CairnCard(borderColor = style.line) {
                Text(
                    text = "Recently Removed (${deletedCurated.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    deletedCurated.take(6).forEach { del ->
                        CairnSecondaryButton(
                            onClick = { viewModel.restoreDeletedCuratedResource(del.id) }
                        ) {
                            Text("Restore: ${del.title.take(24)}")
                        }
                    }
                }
            }
        }
    }

    if (snapshot.resources.isEmpty() && capturedPacks.isEmpty() && capturedResources.isEmpty()) {
        item(key = "vault_resources_empty") {
            CairnEmptyState(
                title = "No saved resources yet",
                message = "Import URLs, PDFs, Markdown research packs, or open your canonical Library to access saved learning items from both Learn and Vault.",
                icon = CairnIcons.Archive,
                categoryKey = "joy",
                action = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnPrimaryButton(onClick = onOpenResourceCapture) {
                            Text("Add / Import Resource")
                        }
                        CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.LIBRARY) }) {
                            Text("Open Library")
                        }
                    }
                }
            )
        }
    } else if (filtered.isEmpty() && capturedPacks.isEmpty() && capturedResources.isEmpty()) {
        item(key = "vault_resources_empty_filter") {
            CairnEmptyState(
                title = "No matching resources",
                message = "Clear your query or switch filters to see other canonical resources shared with Learn.",
                icon = CairnIcons.Globe,
                categoryKey = "rest",
                action = {
                    CairnSecondaryButton(
                        onClick = {
                            onResourceQueryChange("")
                            onSelectType(VaultResourceType.ALL)
                            onSelectTopic(null)
                            onSelectStatus(VaultResourceStatusFilter.ALL)
                        }
                    ) {
                        Text("Reset Filters")
                    }
                }
            )
        }
    } else if (filtered.isNotEmpty()) {
        items(filtered, key = { it.id }) { res ->
            VaultResourceCard(
                item = res,
                onOpen = {
                    when (res.type) {
                        VaultResourceType.EXPLORATION_LINK -> onNavigateGrowth(GrowthHub.EXPLORATION)
                        VaultResourceType.CLX -> {
                            if (res.canonicalId.isNotBlank()) {
                                onOpenClxPackage(res.canonicalId)
                            }
                            onNavigateGrowth(GrowthHub.LIBRARY)
                        }
                        else -> onNavigateGrowth(GrowthHub.LIBRARY)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.vaultPlaybooksSection(
    completedPlaybookIds: List<String>,
    selectedCategoryId: String,
    onSelectCategory: (String) -> Unit,
    expandedGuideId: String?,
    onToggleGuideExpanded: (String?) -> Unit,
    onPracticePlaybook: (String, Boolean) -> Unit
) {
    val categories = EnglishFlagshipCurriculumCatalog.PLAYBOOK_CATEGORIES
    val guides = EnglishFlagshipCurriculumCatalog.PLAYBOOK_GUIDES
    val visibleGuides = if (selectedCategoryId == "all") guides else guides.filter { it.categoryId == selectedCategoryId }

    item(key = "vault_playbooks_header") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.categoryPalette("learning").border) {
            CairnSectionTitle(
                title = "Playbooks",
                subtitle = "Real-life scripts, steps & quick-use guides — shared with English Studio",
                categoryKey = "learning",
                icon = CairnIcons.BookOpen,
                badgeText = "${completedPlaybookIds.size}/${guides.size} practised"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnSelectChip(
                    label = "All",
                    selected = selectedCategoryId == "all",
                    onClick = { onSelectCategory("all") },
                    isEmberHighlight = selectedCategoryId == "all"
                )
                categories.forEach { category ->
                    CairnSelectChip(
                        label = category.shortLabel,
                        selected = selectedCategoryId == category.id,
                        onClick = { onSelectCategory(category.id) },
                        isEmberHighlight = selectedCategoryId == category.id
                    )
                }
            }
        }
    }

    if (visibleGuides.isEmpty()) {
        item(key = "vault_playbooks_empty") {
            CairnEmptyState(
                title = "No playbooks in this category",
                message = "Choose another category or All to view the built-in real-life playbooks.",
                icon = CairnIcons.BookOpen,
                categoryKey = "learning"
            )
        }
    } else {
        items(visibleGuides, key = { "pb_${it.id}" }) { guide ->
            val style = LocalSanctuaryStyle.current
            val isPractised = guide.id in completedPlaybookIds
            val isExpanded = expandedGuideId == guide.id
            CairnCard(borderColor = style.categoryPalette("learning").border) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = guide.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "${guide.categoryLabel} · ${guide.durationMinutes} min · ${guide.blockCategory.replace('-', ' ')}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text3
                            )
                        }
                        if (isPractised) {
                            CairnTagBadge(text = "Practised")
                        }
                    }
                    Text(
                        text = guide.whenToUse,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnSecondaryButton(
                            onClick = { onToggleGuideExpanded(if (isExpanded) null else guide.id) }
                        ) {
                            Text(if (isExpanded) "Hide steps" else "Quick use")
                        }
                    }
                    if (isExpanded) {
                        VaultSubHeading("Steps")
                        guide.steps.forEachIndexed { index, step ->
                            Text(
                                text = "${index + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        if (guide.scripts.isNotEmpty()) {
                            VaultSubHeading("Scripts")
                            guide.scripts.forEach { script ->
                                CairnSunkenBox {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = script.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = style.text
                                        )
                                        Text(
                                            text = script.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = style.text2
                                        )
                                    }
                                }
                            }
                        }
                        VaultSubHeading("Recall check")
                        Text(
                            text = guide.recallPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = style.text
                        )
                        Text(
                            text = guide.recallAnswer,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnPrimaryButton(onClick = { onPracticePlaybook(guide.id, false) }) {
                                Text(if (isPractised) "Practise again" else "Mark practised")
                            }
                            CairnSecondaryButton(onClick = { onPracticePlaybook(guide.id, true) }) {
                                Text("Practise + Recall")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultSubHeading(text: String) {
    val style = LocalSanctuaryStyle.current
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = style.text,
        modifier = Modifier
            .padding(top = 4.dp)
            .semantics { heading() }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultDestinationCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    categoryKey: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    CairnCard(borderColor = style.line) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = pal.ink,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
            CairnTagBadge(text = badge, tint = pal.ink, background = pal.soft, border = pal.border)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnPrimaryButton(onClick = onPrimary) {
                Text(primaryLabel)
            }
            CairnSecondaryButton(onClick = onSecondary) {
                Text(secondaryLabel)
            }
        }
    }
}

@Composable
private fun VaultCompactRow(
    title: String,
    subtitle: String,
    badge: String,
    categoryKey: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = pal.ink,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CairnTagBadge(text = badge, tint = pal.ink, background = pal.soft, border = pal.border)
            Icon(
                imageVector = CairnIcons.ChevronRight,
                contentDescription = null,
                tint = style.text2,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultResourceCard(
    item: VaultSavedResourceItem,
    onOpen: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val pal = style.categoryPalette("joy")
    CairnCard(borderColor = style.line) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CairnTagBadge(text = item.type.label, tint = pal.ink, background = pal.soft, border = pal.border)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CairnTagBadge(text = item.sourceOwnerLabel)
            if (item.topic.isNotBlank()) {
                CairnTagBadge(text = item.topic)
            }
            if (item.statusLabel.isNotBlank()) {
                CairnTagBadge(text = item.statusLabel)
            }
            if (item.isSeededSample) {
                CairnTagBadge(text = "Sample", isEmber = true)
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSecondaryButton(onClick = onOpen) {
                Text("Open")
            }
            if (item.externalUrl != null) {
                CairnSecondaryButton(
                    onClick = {
                        val opened = SafeExternalLinkPolicy.openSafeHttpUrl(context, item.externalUrl)
                        if (!opened) {
                            Toast.makeText(context, "Unable to open this external link safely.", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Open Link")
                }
            }
        }
    }
}
