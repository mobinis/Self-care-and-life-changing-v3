package com.selfcarehero.nativeapp.domain

/**
 * Pure Kotlin derivation layer for the reconstructed Vault workspace.
 *
 * Canonical data owners (zero duplicate stores, zero silent migrations):
 * - Journal & Reflections: AppState.jr + encrypted companion store -> PrivacyRedactedHomeSummary (via SanctuaryRoute.REFLECT)
 * - Weekly Reviews: AppState.weeklyReviews (count only inside Vault; content stays inside ReflectScreen)
 * - Fieldbook: AppState.fieldbookGuides + fieldbookCollections + fieldbookUseLogs
 * - Things I Learned: AppState.learnedItems (shared with Learn recall; one canonical record)
 * - Life Records: LifeAtlasEngine.buildSummary + AppState.lifeAtlasItems + lifeAtlasLogs
 * - Mind Map & Structure: MindMapEngine.computeStats + AppState.nodes + habitStacks
 * - Saved Resources: AppState.bookResources + courses + clxLibrary + videoResources + explorationItems.savedResources
 *   (exact same canonical records discovered from Learn — zero duplicate resource store)
 *
 * Privacy guarantee:
 * - Never reads, stores, or returns journal body text (entry.t), tags (entry.g), mood values (entry.m),
 *   weekly review prose (winsText, frictionNotes), or decrypted companion snippets.
 * - When journal/review lock is active and session is locked, even aggregate counts return null.
 */

enum class VaultSection(val id: String, val label: String) {
    OVERVIEW("overview", "Overview"),
    JOURNAL("journal", "Journal"),
    KNOWLEDGE("knowledge", "Notes"),
    RECORDS("records", "Records"),
    STRUCTURE("structure", "Mind Map"),
    RESOURCES("resources", "Resources")
}

enum class VaultResourceType(val id: String, val label: String) {
    ALL("all", "All"),
    BOOK("book", "Books"),
    COURSE("course", "Courses"),
    CLX("clx", ".clx Packs"),
    VIDEO("video", "Videos"),
    EXPLORATION_LINK("exploration_link", "Links")
}

data class VaultPrivacySummary(
    val pinLockEnabled: Boolean,
    val isUnlocked: Boolean,
    val isJournalLocked: Boolean,
    val isReviewsLocked: Boolean,
    val isUrgesLocked: Boolean,
    val biometricEnabled: Boolean,
    val safeJournalTotalCount: Int?,
    val safeJournalTodayCount: Int?,
    val safeJournalLinkedCount: Int?,
    val hasMoodToday: Boolean?,
    val safeWeeklyReviewsCount: Int?
)

data class VaultFieldbookPreview(
    val id: String,
    val title: String,
    val purposeLabel: String,
    val shapeLabel: String,
    val pinned: Boolean,
    val isSampleStarter: Boolean,
    val linkedLearnedCount: Int,
    val linkedBookCount: Int
)

data class VaultLearnedPreview(
    val id: String,
    val title: String,
    val sourceLabel: String,
    val categoryOrDomain: String
)

data class VaultKnowledgeSummary(
    val fieldbookActiveCount: Int,
    val fieldbookArchivedCount: Int,
    val fieldbookCollectionCount: Int,
    val fieldbookUseLogsCount: Int,
    val learnedTotalCount: Int,
    val learnedBySource: List<Pair<String, Int>>,
    val bookQuotesCount: Int,
    val explorationsCount: Int,
    val fieldbookPreviews: List<VaultFieldbookPreview>,
    val learnedPreviews: List<VaultLearnedPreview>
)

data class VaultRecordsSummary(
    val lifeAtlasSummary: LifeAtlasSummary,
    val populatedRealms: List<Pair<LifeRealm, Int>>,
    val totalLogsCount: Int
)

data class VaultMindMapRootPreview(
    val id: String,
    val label: String,
    val emoji: String,
    val childCount: Int,
    val relationshipCount: Int
)

data class VaultStructureSummary(
    val stats: MindMapStats,
    val rootNodes: List<VaultMindMapRootPreview>,
    val relationshipCount: Int
)

data class VaultSavedResourceItem(
    val id: String,
    val type: VaultResourceType,
    val title: String,
    val subtitle: String,
    val sourceOwnerLabel: String,
    val externalUrl: String?,
    val isSeededSample: Boolean
)

data class VaultWorkspaceSnapshot(
    val todayStr: String,
    val privacy: VaultPrivacySummary,
    val knowledge: VaultKnowledgeSummary,
    val records: VaultRecordsSummary,
    val structure: VaultStructureSummary,
    val resources: List<VaultSavedResourceItem>,
    val hasAnyKnowledgeContent: Boolean,
    val hasAnyRecordsContent: Boolean,
    val hasAnyStructureContent: Boolean,
    val hasAnyResourcesContent: Boolean
)

object VaultWorkspaceEngine {

    fun buildSnapshot(
        state: AppState,
        journalHomeSummary: PrivacyRedactedHomeSummary,
        isUnlocked: Boolean,
        biometricPrefsEnabled: Boolean = false,
        todayStr: String = DateTimeUtils.todayStr()
    ): VaultWorkspaceSnapshot {
        val pinEnabled = state.pinLockEnabled
        val journalLocked = pinEnabled && state.lockJournal && !isUnlocked
        val reviewsLocked = pinEnabled && state.lockReviews == true && !isUnlocked
        val urgesLocked = pinEnabled && state.lockUrges && !isUnlocked
        val bioEnabled = state.biometricUnlockEnabled == true || biometricPrefsEnabled

        val privacy = VaultPrivacySummary(
            pinLockEnabled = pinEnabled,
            isUnlocked = isUnlocked,
            isJournalLocked = journalLocked,
            isReviewsLocked = reviewsLocked,
            isUrgesLocked = urgesLocked,
            biometricEnabled = bioEnabled,
            safeJournalTotalCount = if (journalLocked) null else journalHomeSummary.totalActiveCount,
            safeJournalTodayCount = if (journalLocked) null else journalHomeSummary.todayCount,
            safeJournalLinkedCount = if (journalLocked) null else journalHomeSummary.linkedCount,
            hasMoodToday = if (journalLocked) null else journalHomeSummary.hasMoodToday,
            safeWeeklyReviewsCount = if (reviewsLocked) null else state.weeklyReviews.size
        )

        val knowledge = buildKnowledgeSummary(state)
        val records = buildRecordsSummary(state, todayStr)
        val structure = buildStructureSummary(state, todayStr)
        val resources = buildSavedResources(state)

        return VaultWorkspaceSnapshot(
            todayStr = todayStr,
            privacy = privacy,
            knowledge = knowledge,
            records = records,
            structure = structure,
            resources = resources,
            hasAnyKnowledgeContent = (
                knowledge.fieldbookActiveCount > 0 ||
                    knowledge.learnedTotalCount > 0 ||
                    knowledge.bookQuotesCount > 0 ||
                    knowledge.explorationsCount > 0
                ),
            hasAnyRecordsContent = records.lifeAtlasSummary.totalActive > 0 || records.lifeAtlasSummary.totalArchived > 0,
            hasAnyStructureContent = structure.stats.activeNodeCount > 0 || structure.stats.archivedCount > 0,
            hasAnyResourcesContent = resources.isNotEmpty()
        )
    }

    fun filterResourcesByType(
        resources: List<VaultSavedResourceItem>,
        type: VaultResourceType
    ): List<VaultSavedResourceItem> {
        if (type == VaultResourceType.ALL) return resources
        return resources.filter { it.type == type }
    }

    private fun buildKnowledgeSummary(state: AppState): VaultKnowledgeSummary {
        val guides = state.fieldbookGuides.orEmpty()
        val activeGuides = guides.filterNot { it.archived }
        val archivedGuides = guides.count { it.archived }
        val collectionsCount = state.fieldbookCollections.orEmpty().size
        val useLogsCount = state.fieldbookUseLogs.orEmpty().size

        val purposeLabels = FieldbookEngine.PURPOSE_CATALOG.associate { it.id to it.label }
        val shapeLabels = FieldbookEngine.SHAPE_CATALOG.associate { it.id to it.label }

        val fieldbookPreviews = activeGuides
            .sortedWith(
                compareByDescending<FieldbookGuide> { it.pinned }
                    .thenByDescending { it.updatedAtMs }
                    .thenBy { it.title.lowercase() }
            )
            .take(6)
            .map { g ->
                VaultFieldbookPreview(
                    id = g.id,
                    title = g.title.ifBlank { "Untitled guide" },
                    purposeLabel = purposeLabels[g.purpose] ?: g.purpose.replace('_', ' ').replaceFirstChar { it.uppercase() },
                    shapeLabel = shapeLabels[g.shape] ?: g.shape.replace('_', ' ').replaceFirstChar { it.uppercase() },
                    pinned = g.pinned,
                    isSampleStarter = g.isSampleStarter,
                    linkedLearnedCount = g.linkedLearnedItemIds.size,
                    linkedBookCount = g.linkedBookIds.size
                )
            }

        val learned = state.learnedItems.orEmpty()
        val learnedBySource = learned
            .groupBy { normalizeSourceLabel(it.sourceType) }
            .map { (label, list) -> label to list.size }
            .sortedByDescending { it.second }

        val learnedPreviews = learned
            .sortedByDescending { it.updatedAt.coerceAtLeast(it.createdAt) }
            .take(6)
            .map { item ->
                VaultLearnedPreview(
                    id = item.id,
                    title = item.title.ifBlank { "Untitled note" },
                    sourceLabel = normalizeSourceLabel(item.sourceType),
                    categoryOrDomain = item.domain?.takeIf { it.isNotBlank() }
                        ?: item.category?.takeIf { it.isNotBlank() }
                        ?: "General"
                )
            }

        val bookQuotesCount = state.bookResources.sumOf { it.favoriteQuotes.orEmpty().size }
        val explorationsCount = state.explorationItems.orEmpty().size

        return VaultKnowledgeSummary(
            fieldbookActiveCount = activeGuides.size,
            fieldbookArchivedCount = archivedGuides,
            fieldbookCollectionCount = collectionsCount,
            fieldbookUseLogsCount = useLogsCount,
            learnedTotalCount = learned.size,
            learnedBySource = learnedBySource,
            bookQuotesCount = bookQuotesCount,
            explorationsCount = explorationsCount,
            fieldbookPreviews = fieldbookPreviews,
            learnedPreviews = learnedPreviews
        )
    }

    private fun buildRecordsSummary(state: AppState, todayStr: String): VaultRecordsSummary {
        val summary = LifeAtlasEngine.buildSummary(appState = state, todayStr = todayStr)
        val populatedRealms = LifeRealm.entries
            .mapNotNull { realm ->
                val count = summary.realmCounts[realm] ?: 0
                if (count > 0) realm to count else null
            }
            .sortedByDescending { it.second }
        return VaultRecordsSummary(
            lifeAtlasSummary = summary,
            populatedRealms = populatedRealms,
            totalLogsCount = state.lifeAtlasLogs.orEmpty().size
        )
    }

    private fun buildStructureSummary(state: AppState, todayStr: String): VaultStructureSummary {
        val stats = MindMapEngine.computeStats(
            nodes = state.nodes,
            habitStacks = state.habitStacks,
            ev = state.ev,
            todayStr = todayStr
        )
        val activeNodes = state.nodes.filterNot(MindMapEngine::isArchived)
        val activeIds = activeNodes.map { it.id }.toSet()
        val childrenByParent = activeNodes.groupBy { it.p }
        val roots = activeNodes
            .filter { it.p == "0" }
            .sortedBy { it.n.lowercase() }
            .take(8)
            .map { root ->
                val subtreeIds = collectSubtreeIds(root.id, childrenByParent)
                val childCount = childrenByParent[root.id].orEmpty().size
                val relCount = state.habitStacks.count { link ->
                    link.triggerHabitId in activeIds &&
                        link.followUpHabitId in activeIds &&
                        (link.triggerHabitId in subtreeIds || link.followUpHabitId in subtreeIds)
                }
                VaultMindMapRootPreview(
                    id = root.id,
                    label = root.n.ifBlank { "Untitled branch" },
                    emoji = root.e.ifBlank { "🌿" },
                    childCount = childCount,
                    relationshipCount = relCount
                )
            }
        return VaultStructureSummary(
            stats = stats,
            rootNodes = roots,
            relationshipCount = stats.relationshipCount
        )
    }

    private fun collectSubtreeIds(
        rootId: String,
        childrenByParent: Map<String, List<NodeItem>>
    ): Set<String> {
        val visited = mutableSetOf<String>()
        val stack = ArrayDeque<String>()
        stack.addLast(rootId)
        while (stack.isNotEmpty()) {
            val id = stack.removeLast()
            if (visited.add(id)) {
                childrenByParent[id].orEmpty().forEach { child ->
                    if (child.id !in visited) stack.addLast(child.id)
                }
            }
        }
        return visited
    }

    private fun buildSavedResources(state: AppState): List<VaultSavedResourceItem> {
        val out = mutableListOf<VaultSavedResourceItem>()

        state.bookResources.forEach { book ->
            val safeUrl = SafeExternalLinkPolicy.normalizeSafeHttpUrl(book.externalUrl)
            out += VaultSavedResourceItem(
                id = "vault_book_${book.id}",
                type = VaultResourceType.BOOK,
                title = book.title.ifBlank { "Untitled book" },
                subtitle = book.author.ifBlank { book.subtitle.ifBlank { "Book record" } },
                sourceOwnerLabel = "Canonical Library",
                externalUrl = safeUrl,
                isSeededSample = LibraryResourceEngine.isSeededSampleBook(book)
            )
        }

        state.courses.orEmpty().forEach { course ->
            val safeUrl = SafeExternalLinkPolicy.normalizeSafeHttpUrl(course.externalUrl)
            out += VaultSavedResourceItem(
                id = "vault_course_${course.id}",
                type = VaultResourceType.COURSE,
                title = course.title.ifBlank { "Untitled course" },
                subtitle = course.providerOrInstructor.ifBlank { course.subtitle.ifBlank { "Course record" } },
                sourceOwnerLabel = "Canonical Courses",
                externalUrl = safeUrl,
                isSeededSample = CourseAndLearningProgressionEngine.isSeededSampleCourse(course)
            )
        }

        val clxLib = state.clxLibrary
        clxLib?.packages?.values.orEmpty().forEach { pkg ->
            val unitCount = ClxLearningEngine.listUnits(pkg).size
            out += VaultSavedResourceItem(
                id = "vault_clx_${pkg.manifest.packageId}",
                type = VaultResourceType.CLX,
                title = pkg.manifest.title,
                subtitle = pkg.manifest.subtitle.ifBlank { "$unitCount unit(s) · .clx pack" },
                sourceOwnerLabel = "Canonical .clx Library",
                externalUrl = null,
                isSeededSample = false
            )
        }

        state.videoResources.forEach { vid ->
            val safeUrl = SafeExternalLinkPolicy.normalizeSafeHttpUrl(vid.url)
            out += VaultSavedResourceItem(
                id = "vault_vid_${vid.id}",
                type = VaultResourceType.VIDEO,
                title = vid.title.ifBlank { "Untitled video" },
                subtitle = vid.durationLabel.ifBlank { if (safeUrl == null) "No safe link attached" else "External video" },
                sourceOwnerLabel = "Canonical Library",
                externalUrl = safeUrl,
                isSeededSample = LibraryResourceEngine.isSeededSampleVideo(vid)
            )
        }

        state.explorationItems.orEmpty().forEach { exp ->
            exp.savedResources.forEachIndexed { idx, sr ->
                val safeUrl = sr.url?.let { SafeExternalLinkPolicy.normalizeSafeHttpUrl(it) }
                out += VaultSavedResourceItem(
                    id = "vault_exp_res_${exp.id}_$idx",
                    type = VaultResourceType.EXPLORATION_LINK,
                    title = sr.title.ifBlank { exp.title.ifBlank { "Saved link" } },
                    subtitle = exp.title.ifBlank { "Exploration resource" },
                    sourceOwnerLabel = "Explorations",
                    externalUrl = safeUrl,
                    isSeededSample = false
                )
            }
        }

        return out
    }

    private fun normalizeSourceLabel(raw: String?): String {
        return when (raw?.trim()?.lowercase()) {
            null, "", "experience" -> "Personal Note"
            "fieldbook" -> "Fieldbook"
            "book" -> "Book Insight"
            "course" -> "Course"
            "video" -> "Video"
            "personal_dev_studio" -> "Personal Dev"
            else -> raw.trim().replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
    }
}
