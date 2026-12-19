package com.selfcarehero.nativeapp.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class MindMapViewMode(val id: String, val label: String) {
    OUTLINE("outline", "Structured Outline"),
    CANVAS("canvas", "Constellation Map"),
    RADIAL("radial", "Hierarchy Tree");

    companion object {
        fun fromId(raw: String?): MindMapViewMode {
            val normalized = raw?.trim()?.lowercase()
            return when (normalized) {
                "tree", "outline" -> OUTLINE
                "radial", "hierarchy" -> RADIAL
                else -> CANVAS
            }
        }
    }
}

data class MindMapValidation(
    val valid: Boolean,
    val error: String? = null
)

data class MindMapTreeBranch(
    val node: NodeItem,
    val depth: Int,
    val descendantCount: Int,
    val directChildCount: Int,
    val isMatched: Boolean,
    val children: List<MindMapTreeBranch>
)

data class MindMapLayoutPoint(
    val id: String,
    val label: String,
    val emoji: String,
    val kind: String = "skill", // "center" | "pillar" | "skill"
    val pillarId: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val depth: Int,
    val colorKey: String = "ember",
    val hexColor: String? = null,
    val parentId: String? = null,
    val parentX: Float? = null,
    val parentY: Float? = null,
    val nodeItem: NodeItem? = null,
    val width: Float = 188f,
    val height: Float = 64f,
    val side: Int = 1, // -1 = left branch, 0 = spine root, 1 = right branch
    val childCount: Int = 0,
    val hiddenDescendantCount: Int = 0,
    val isCollapsed: Boolean = false,
    val isMatched: Boolean = false,
    val isDimmed: Boolean = false,
    val isOnSelectedPath: Boolean = false
)

data class MindMapEdge(
    val id: String,
    val fromId: String,
    val toId: String,
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val kind: String, // "hierarchy" | "relationship"
    val label: String = "",
    val colorKey: String = "body",
    val side: Int = 1,
    val isHighlighted: Boolean = false,
    val isDimmed: Boolean = false
)

data class MindMapLayoutResult(
    val nodes: List<MindMapLayoutPoint>,
    val edges: List<MindMapEdge>,
    val totalVisibleNodes: Int,
    val isClippedForSafety: Boolean
)

data class MindMapViewportTransform(
    val zoom: Float,
    val panX: Float,
    val panY: Float
)

data class MindMapNodeRelationship(
    val link: HabitStackLink,
    val sourceNode: NodeItem?,
    val targetNode: NodeItem?,
    val direction: String, // "outgoing" | "incoming"
    val relationLabel: String
)

data class MindMapUndoSnapshot(
    val label: String,
    val nodes: List<NodeItem>,
    val habitStacks: List<HabitStackLink>
)

data class MindMapMutationResult(
    val nodes: List<NodeItem>,
    val habitStacks: List<HabitStackLink>,
    val validation: MindMapValidation,
    val affectedNodeId: String? = null,
    val affectedCount: Int = 0
)

data class MindMapStats(
    val rootCount: Int,
    val activeNodeCount: Int,
    val archivedCount: Int,
    val relationshipCount: Int,
    val doneTodayCount: Int
)

/**
 * Pure domain & spatial layout engine for Cairn Concept Architecture Studio.
 * Grounded in Novak's Concept Mapping (hierarchical propositions + integrative cross-links)
 * and Miller's Chunking (progressive branch focus & collision-free card-tree layout).
 * Zero Android dependencies so unit tests execute rapidly on JVM.
 */
object MindMapEngine {

    const val MAX_TITLE_LENGTH = 80
    const val MAX_CANVAS_NODES = 160

    const val CENTER_CARD_W = 148f
    const val CENTER_CARD_H = 60f
    const val PILLAR_CARD_W = 204f
    const val PILLAR_CARD_H = 70f
    const val CHILD_CARD_W = 190f
    const val CHILD_CARD_H = 64f
    const val HORIZONTAL_LEVEL_GAP = 64f
    const val VERTICAL_SIBLING_GAP = 18f
    const val TOPDOWN_COL_GAP = 22f
    const val TOPDOWN_ROW_GAP = 64f

    val DEFAULT_RELATION_LABELS = listOf(
        "Supports",
        "Prerequisite for",
        "Reinforces",
        "Stacks into",
        "Balances"
    )

    val DEFAULT_ROOT_COLORS = listOf(
        "#3D7A5A",
        "#4E6E8E",
        "#B86A36",
        "#6E5A8A",
        "#A65252",
        "#7B7870"
    )

    val SUPPORTED_NATURES = listOf("skill", "habit", "technique", "concept", "course")
    val SUPPORTED_IMPORTANCES = listOf("critical", "high", "medium", "low")
    val SUPPORTED_ROUTINE_TIMES = listOf("morning", "afternoon", "evening", "anytime")

    fun validateNodeTitle(title: String): MindMapValidation {
        val clean = title.trim()
        if (clean.isEmpty()) {
            return MindMapValidation(false, "Enter a node title.")
        }
        if (clean.length > MAX_TITLE_LENGTH) {
            return MindMapValidation(false, "Title must be $MAX_TITLE_LENGTH characters or less.")
        }
        return MindMapValidation(true)
    }

    fun isArchived(node: NodeItem): Boolean = node.isArchived == true

    fun collectDescendantIds(
        nodes: List<NodeItem>,
        rootId: String,
        includeArchived: Boolean = true
    ): Set<String> {
        val scoped = if (includeArchived) nodes else nodes.filterNot(::isArchived)
        val childrenByParent = scoped.groupBy { it.p }
        val visited = linkedSetOf<String>()
        val stack = ArrayDeque<String>()
        childrenByParent[rootId].orEmpty().forEach { stack.addLast(it.id) }
        while (stack.isNotEmpty()) {
            val cur = stack.removeAt(0)
            if (cur == rootId || !visited.add(cur)) continue
            childrenByParent[cur].orEmpty().forEach { child ->
                if (child.id !in visited && child.id != rootId) {
                    stack.addLast(child.id)
                }
            }
        }
        return visited
    }

    fun collectAncestorIds(nodes: List<NodeItem>, targetId: String): Set<String> {
        val byId = nodes.associateBy { it.id }
        val ancestors = linkedSetOf<String>()
        var cur = byId[targetId]
        var guard = 0
        while (cur != null && cur.p != "0" && guard < 120) {
            if (!ancestors.add(cur.p)) break
            cur = byId[cur.p]
            guard++
        }
        return ancestors
    }

    fun resolveRootPillarId(nodes: List<NodeItem>, nodeId: String): String {
        val byId = nodes.associateBy { it.id }
        var cur = byId[nodeId] ?: return "body"
        val visited = hashSetOf(cur.id)
        var guard = 0
        while (cur.p != "0" && guard < 120) {
            val parent = byId[cur.p] ?: break
            if (!visited.add(parent.id)) break
            cur = parent
            guard++
        }
        return cur.id.ifBlank { "body" }
    }

    fun buildParentBreadcrumb(nodes: List<NodeItem>, nodeId: String): String {
        val byId = nodes.associateBy { it.id }
        val parts = mutableListOf<String>()
        var cur = byId[nodeId]
        var guard = 0
        val seen = mutableSetOf<String>()
        while (cur != null && cur.p != "0" && guard < 20) {
            val parent = byId[cur.p] ?: break
            if (!seen.add(parent.id)) break
            parts.add(parent.n)
            cur = parent
            guard++
        }
        return if (parts.isEmpty()) "Top-level Pillar" else parts.reversed().joinToString(" › ")
    }

    fun createRootPillar(
        nodes: List<NodeItem>,
        title: String,
        emoji: String = "🌿",
        colorHex: String? = null,
        description: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<NodeItem>, NodeItem?> {
        val validation = validateNodeTitle(title)
        if (!validation.valid) return nodes to null

        val activeRoots = nodes.filter { it.p == "0" && !isArchived(it) }
        val maxOrder = activeRoots.maxOfOrNull { it.order ?: 0 } ?: 0
        val cleanTitle = title.trim()
        val id = buildUniqueId(nodes, "pillar_${nowMs}_${abs(cleanTitle.hashCode()) % 1000}")
        val created = NodeItem(
            id = id,
            p = "0",
            e = emoji.trim().ifBlank { "🌿" }.take(4),
            n = cleanTitle,
            k = "check",
            g = 1,
            nature = "skill",
            importance = "high",
            color = colorHex?.trim()?.takeIf { it.isNotEmpty() }
                ?: DEFAULT_ROOT_COLORS[activeRoots.size % DEFAULT_ROOT_COLORS.size],
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            isCustom = true,
            isArchived = false,
            order = maxOrder + 1,
            masteryLevel = 3
        )
        return (nodes + created) to created
    }

    fun addChildNode(
        nodes: List<NodeItem>,
        parentId: String,
        title: String,
        emoji: String = "🌱",
        nature: String = "skill",
        importance: String = "medium",
        routineTime: String = "anytime",
        whyLearn: String? = null,
        note: String? = null,
        ifThenAnchor: String? = null,
        masteryLevel: Int = 3,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<NodeItem>, NodeItem?> {
        val validation = validateNodeTitle(title)
        if (!validation.valid) return nodes to null
        val parentExists = parentId == "0" || nodes.any { it.id == parentId && !isArchived(it) }
        if (!parentExists) return nodes to null

        val siblings = nodes.filter { it.p == parentId && !isArchived(it) }
        val maxOrder = siblings.maxOfOrNull { it.order ?: 0 } ?: 0
        val cleanTitle = title.trim()
        val id = buildUniqueId(nodes, "node_${nowMs}_${abs(cleanTitle.hashCode()) % 1000}")
        val safeNature = if (nature in SUPPORTED_NATURES) nature else "skill"
        val safeImportance = if (importance in SUPPORTED_IMPORTANCES) importance else "medium"
        val safeRoutine = if (routineTime in SUPPORTED_ROUTINE_TIMES) routineTime else "anytime"
        val created = NodeItem(
            id = id,
            p = parentId,
            e = emoji.trim().ifBlank { "🌱" }.take(4),
            n = cleanTitle,
            k = "check",
            g = 1,
            nature = safeNature,
            importance = safeImportance,
            routineTime = safeRoutine,
            whyLearn = whyLearn?.trim()?.takeIf { it.isNotEmpty() },
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            ifThenAnchor = ifThenAnchor?.trim()?.takeIf { it.isNotEmpty() },
            isCustom = true,
            isArchived = false,
            order = maxOrder + 1,
            masteryLevel = masteryLevel.coerceIn(0, 10)
        )
        return (nodes + created) to created
    }

    fun updateNodeDetails(
        nodes: List<NodeItem>,
        nodeId: String,
        title: String? = null,
        emoji: String? = null,
        nature: String? = null,
        importance: String? = null,
        routineTime: String? = null,
        note: String? = null,
        whyLearn: String? = null,
        lifeBenefits: String? = null,
        targetDeadline: String? = null,
        ifThenAnchor: String? = null,
        masteryLevel: Int? = null,
        colorHex: String? = null,
        updateTextFields: Boolean = true
    ): Pair<List<NodeItem>, MindMapValidation> {
        val existing = nodes.firstOrNull { it.id == nodeId }
            ?: return nodes to MindMapValidation(false, "Node not found.")

        val resolvedTitle = if (title != null) {
            val v = validateNodeTitle(title)
            if (!v.valid) return nodes to v
            title.trim()
        } else {
            existing.n
        }

        val updatedNodes = nodes.map { n ->
            if (n.id != nodeId) {
                n
            } else if (!updateTextFields) {
                n.copy(
                    n = resolvedTitle,
                    masteryLevel = masteryLevel?.coerceIn(0, 10) ?: n.masteryLevel
                )
            } else {
                n.copy(
                    n = resolvedTitle,
                    e = emoji?.trim()?.takeIf { it.isNotEmpty() }?.take(4) ?: n.e,
                    nature = nature?.takeIf { it in SUPPORTED_NATURES } ?: n.nature,
                    importance = importance?.takeIf { it in SUPPORTED_IMPORTANCES } ?: n.importance,
                    routineTime = routineTime?.takeIf { it in SUPPORTED_ROUTINE_TIMES } ?: n.routineTime,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    whyLearn = whyLearn?.trim()?.takeIf { it.isNotEmpty() },
                    lifeBenefits = lifeBenefits?.trim()?.takeIf { it.isNotEmpty() },
                    targetDeadline = targetDeadline?.trim()?.takeIf { it.isNotEmpty() },
                    ifThenAnchor = ifThenAnchor?.trim()?.takeIf { it.isNotEmpty() },
                    masteryLevel = masteryLevel?.coerceIn(0, 10) ?: n.masteryLevel,
                    color = colorHex?.trim()?.takeIf { it.isNotEmpty() } ?: n.color
                )
            }
        }
        return updatedNodes to MindMapValidation(true)
    }

    fun canMoveNodeToParent(
        nodes: List<NodeItem>,
        nodeId: String,
        newParentId: String
    ): MindMapValidation {
        val target = nodes.firstOrNull { it.id == nodeId }
            ?: return MindMapValidation(false, "Node not found.")
        if (nodeId == newParentId) {
            return MindMapValidation(false, "A node cannot be moved inside itself.")
        }
        if (target.p == newParentId) {
            return MindMapValidation(false, "Node is already inside that parent.")
        }
        if (newParentId != "0") {
            val dest = nodes.firstOrNull { it.id == newParentId && !isArchived(it) }
                ?: return MindMapValidation(false, "Destination parent does not exist.")
            val descendants = collectDescendantIds(nodes, nodeId, includeArchived = true)
            if (dest.id in descendants) {
                return MindMapValidation(false, "Cannot move a branch inside its own descendant.")
            }
        }
        return MindMapValidation(true)
    }

    fun moveNodeToParent(
        nodes: List<NodeItem>,
        nodeId: String,
        newParentId: String
    ): Pair<List<NodeItem>, MindMapValidation> {
        val validation = canMoveNodeToParent(nodes, nodeId, newParentId)
        if (!validation.valid) return nodes to validation

        val targetSiblings = nodes.filter { it.p == newParentId && !isArchived(it) }
        val nextOrder = (targetSiblings.maxOfOrNull { it.order ?: 0 } ?: 0) + 1
        val nextNodes = nodes.map { n ->
            if (n.id == nodeId) n.copy(p = newParentId, order = nextOrder) else n
        }
        return nextNodes to MindMapValidation(true)
    }

    fun listValidMoveTargets(
        nodes: List<NodeItem>,
        nodeId: String
    ): List<NodeItem> {
        val target = nodes.firstOrNull { it.id == nodeId } ?: return emptyList()
        val forbidden = collectDescendantIds(nodes, nodeId, includeArchived = true) + nodeId
        return nodes
            .filter { !isArchived(it) && it.id !in forbidden && it.id != target.p }
            .sortedWith(
                compareBy<NodeItem> { if (it.p == "0") 0 else 1 }
                    .thenBy { it.order ?: Int.MAX_VALUE }
                    .thenBy { it.n.lowercase() }
            )
    }

    fun reorderSibling(
        nodes: List<NodeItem>,
        nodeId: String,
        direction: String // "up" | "down"
    ): List<NodeItem> {
        val target = nodes.firstOrNull { it.id == nodeId && !isArchived(it) } ?: return nodes
        val siblings = sortChildren(nodes.filter { it.p == target.p && !isArchived(it) }, target.p)
        val idx = siblings.indexOfFirst { it.id == nodeId }
        if (idx == -1) return nodes
        val swapIdx = if (direction == "up") idx - 1 else idx + 1
        if (swapIdx !in siblings.indices) return nodes

        val mutable = siblings.toMutableList()
        val moved = mutable.removeAt(idx)
        mutable.add(swapIdx, moved)

        val orderMap = mutable.mapIndexed { i, n -> n.id to (i + 1) }.toMap()
        return nodes.map { n ->
            val newOrder = orderMap[n.id]
            if (newOrder != null) n.copy(order = newOrder) else n
        }
    }

    fun validateRelationship(
        nodes: List<NodeItem>,
        existingLinks: List<HabitStackLink>,
        sourceId: String,
        targetId: String
    ): MindMapValidation {
        if (sourceId.isBlank() || targetId.isBlank()) {
            return MindMapValidation(false, "Choose both nodes to connect.")
        }
        if (sourceId == targetId) {
            return MindMapValidation(false, "Cannot link a node to itself.")
        }
        val sourceExists = nodes.any { it.id == sourceId && !isArchived(it) }
        val targetExists = nodes.any { it.id == targetId && !isArchived(it) }
        if (!sourceExists || !targetExists) {
            return MindMapValidation(false, "Both connected nodes must be active.")
        }
        val duplicate = existingLinks.any { it.triggerHabitId == sourceId && it.followUpHabitId == targetId }
        if (duplicate) {
            return MindMapValidation(false, "This relationship already exists.")
        }
        return MindMapValidation(true)
    }

    fun createRelationship(
        nodes: List<NodeItem>,
        existingLinks: List<HabitStackLink>,
        sourceId: String,
        targetId: String,
        relationLabel: String = "Supports",
        bonusXp: Int = 10
    ): Pair<List<HabitStackLink>, MindMapValidation> {
        val validation = validateRelationship(nodes, existingLinks, sourceId, targetId)
        if (!validation.valid) return existingLinks to validation

        val cleanLabel = relationLabel.trim().ifBlank { "Supports" }.take(40)
        val link = HabitStackLink(
            triggerHabitId = sourceId,
            followUpHabitId = targetId,
            momentumBonusXp = bonusXp.coerceIn(0, 100),
            promptMessage = cleanLabel
        )
        return (existingLinks + link) to MindMapValidation(true)
    }

    fun removeRelationship(
        existingLinks: List<HabitStackLink>,
        sourceId: String,
        targetId: String
    ): List<HabitStackLink> {
        return existingLinks.filterNot {
            it.triggerHabitId == sourceId && it.followUpHabitId == targetId
        }
    }

    fun getRelationshipsForNode(
        nodeId: String,
        nodes: List<NodeItem>,
        links: List<HabitStackLink>,
        includeArchived: Boolean = false
    ): List<MindMapNodeRelationship> {
        val byId = nodes.associateBy { it.id }
        val out = mutableListOf<MindMapNodeRelationship>()
        links.forEach { link ->
            val src = byId[link.triggerHabitId]
            val dst = byId[link.followUpHabitId]
            val visibleSrc = src != null && (includeArchived || !isArchived(src))
            val visibleDst = dst != null && (includeArchived || !isArchived(dst))
            if (!visibleSrc || !visibleDst) return@forEach

            val label = link.promptMessage.trim().ifBlank { "Supports" }
            if (link.triggerHabitId == nodeId) {
                out.add(
                    MindMapNodeRelationship(
                        link = link,
                        sourceNode = src,
                        targetNode = dst,
                        direction = "outgoing",
                        relationLabel = label
                    )
                )
            } else if (link.followUpHabitId == nodeId) {
                out.add(
                    MindMapNodeRelationship(
                        link = link,
                        sourceNode = src,
                        targetNode = dst,
                        direction = "incoming",
                        relationLabel = label
                    )
                )
            }
        }
        return out
    }

    fun archiveNodeSubtree(
        nodes: List<NodeItem>,
        targetId: String,
        archived: Boolean = true
    ): Pair<List<NodeItem>, Int> {
        if (nodes.none { it.id == targetId }) return nodes to 0
        val affected = collectDescendantIds(nodes, targetId, includeArchived = true) + targetId
        var changedCount = 0
        val nextNodes = nodes.map { n ->
            if (n.id in affected && (n.isArchived == true) != archived) {
                changedCount++
                n.copy(isArchived = archived)
            } else {
                n
            }
        }
        return nextNodes to changedCount
    }

    fun deleteNodeSubtree(
        nodes: List<NodeItem>,
        links: List<HabitStackLink>,
        targetId: String
    ): MindMapMutationResult {
        if (nodes.none { it.id == targetId }) {
            return MindMapMutationResult(
                nodes = nodes,
                habitStacks = links,
                validation = MindMapValidation(false, "Node not found.")
            )
        }
        val toDelete = collectDescendantIds(nodes, targetId, includeArchived = true) + targetId
        val nextNodes = nodes.filterNot { it.id in toDelete }
        val nextLinks = links.filterNot { it.triggerHabitId in toDelete || it.followUpHabitId in toDelete }
        return MindMapMutationResult(
            nodes = nextNodes,
            habitStacks = nextLinks,
            validation = MindMapValidation(true),
            affectedNodeId = targetId,
            affectedCount = toDelete.size
        )
    }

    fun findMatchingNodeIds(
        nodes: List<NodeItem>,
        query: String,
        includeArchived: Boolean = false
    ): Set<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptySet()
        return nodes
            .asSequence()
            .filter { includeArchived || !isArchived(it) }
            .filter {
                it.n.lowercase().contains(q) ||
                    it.note?.lowercase()?.contains(q) == true ||
                    it.whyLearn?.lowercase()?.contains(q) == true ||
                    it.ifThenAnchor?.lowercase()?.contains(q) == true ||
                    it.nature.lowercase().contains(q)
            }
            .map { it.id }
            .toSet()
    }

    fun buildOutlineTree(
        nodes: List<NodeItem>,
        searchQuery: String = "",
        rootPillarId: String = "all",
        focusedBranchId: String? = null,
        includeArchived: Boolean = false
    ): List<MindMapTreeBranch> {
        val scopedNodes = if (includeArchived) nodes else nodes.filterNot(::isArchived)
        val query = searchQuery.trim().lowercase()
        val matchedIds = if (query.isEmpty()) emptySet() else findMatchingNodeIds(scopedNodes, query, includeArchived = true)

        val visibleBranchIds = mutableSetOf<String>()
        if (query.isNotEmpty()) {
            matchedIds.forEach { id ->
                visibleBranchIds.add(id)
                visibleBranchIds.addAll(collectAncestorIds(scopedNodes, id))
            }
        }

        val byParent = scopedNodes.groupBy { it.p }.mapValues { (parentId, list) ->
            sortChildren(list, parentId)
        }

        fun buildBranch(node: NodeItem, depth: Int, visited: Set<String>): MindMapTreeBranch {
            val nextVisited = visited + node.id
            val rawChildren = byParent[node.id].orEmpty().filter { it.id !in nextVisited }
            val filteredChildren = if (query.isNotEmpty()) {
                rawChildren.filter { it.id in visibleBranchIds || node.id in matchedIds }
            } else {
                rawChildren
            }
            val builtChildren = filteredChildren.map { buildBranch(it, depth + 1, nextVisited) }
            val descendants = builtChildren.sumOf { 1 + it.descendantCount }
            return MindMapTreeBranch(
                node = node,
                depth = depth,
                descendantCount = descendants,
                directChildCount = rawChildren.size,
                isMatched = node.id in matchedIds,
                children = builtChildren
            )
        }

        val focusedNode = focusedBranchId?.let { fid -> scopedNodes.firstOrNull { it.id == fid } }
        if (focusedNode != null) {
            return listOf(buildBranch(focusedNode, 0, emptySet()))
        }

        var roots = byParent["0"].orEmpty()
        if (rootPillarId != "all") {
            roots = roots.filter { it.id == rootPillarId }
        }
        if (query.isNotEmpty()) {
            roots = roots.filter { it.id in visibleBranchIds || it.id in matchedIds }
        }
        return roots.map { buildBranch(it, 0, emptySet()) }
    }

    /**
     * Brand-new Collision-Free Concept Architecture Layout Engine.
     * Supports:
     * 1. Balanced Split Constellation (MindMapViewMode.CANVAS): Central spine root with balanced Left & Right
     *    subtree columns, or crisp Left-to-Right flow when focused on a single pillar/subtree.
     * 2. Top-Down Hierarchy Tree (MindMapViewMode.RADIAL): Structured top-down differentiation (Novak 1990).
     * Guarantees ZERO overlapping card boxes across any node count.
     */
    fun computeConstellationLayout(
        nodes: List<NodeItem>,
        habitStacks: List<HabitStackLink> = emptyList(),
        viewMode: MindMapViewMode = MindMapViewMode.CANVAS,
        rootPillarId: String = "all",
        focusedBranchId: String? = null,
        searchQuery: String = "",
        selectedNodeId: String? = null,
        collapsedBranchIds: Set<String> = emptySet(),
        includeArchived: Boolean = false,
        maxCanvasNodes: Int = MAX_CANVAS_NODES
    ): MindMapLayoutResult {
        val scoped = if (includeArchived) nodes else nodes.filterNot(::isArchived)
        if (scoped.isEmpty()) {
            return MindMapLayoutResult(
                nodes = emptyList(),
                edges = emptyList(),
                totalVisibleNodes = 0,
                isClippedForSafety = false
            )
        }

        val query = searchQuery.trim().lowercase()
        val matchedIds = if (query.isEmpty()) emptySet() else findMatchingNodeIds(scoped, query, includeArchived = true)
        val illuminatedIds = mutableSetOf<String>()
        if (matchedIds.isNotEmpty()) {
            matchedIds.forEach { id ->
                illuminatedIds.add(id)
                illuminatedIds.addAll(collectAncestorIds(scoped, id))
            }
        }
        val selectedPathIds = if (!selectedNodeId.isNullOrBlank()) {
            collectAncestorIds(scoped, selectedNodeId) + selectedNodeId
        } else {
            emptySet()
        }

        val byId = scoped.associateBy { it.id }
        val byParent = scoped.groupBy { it.p }.mapValues { (parentId, list) ->
            sortChildren(list, parentId)
        }

        val safeCap = max(12, maxCanvasNodes)
        val outPoints = mutableListOf<MindMapLayoutPoint>()
        val outEdges = mutableListOf<MindMapEdge>()
        val visited = mutableSetOf<String>()
        var totalVisibleCount = 0
        var clipped = false

        fun tryAddPoint(point: MindMapLayoutPoint): Boolean {
            totalVisibleCount++
            if (outPoints.size >= safeCap) {
                clipped = true
                return false
            }
            outPoints.add(point)
            return true
        }

        fun cardDimensions(isRootPillar: Boolean): Pair<Float, Float> {
            return if (isRootPillar) PILLAR_CARD_W to PILLAR_CARD_H else CHILD_CARD_W to CHILD_CARD_H
        }

        fun countHiddenDescendants(nodeId: String): Int {
            return collectDescendantIds(scoped, nodeId, includeArchived = true).size
        }

        fun visibleChildrenOf(nodeId: String, seen: Set<String>): List<NodeItem> {
            if (nodeId in collapsedBranchIds) return emptyList()
            val raw = byParent[nodeId].orEmpty().filter { it.id !in seen }
            return if (query.isNotEmpty()) {
                raw.filter { it.id in illuminatedIds || nodeId in matchedIds }
            } else {
                raw
            }
        }

        fun isDimmedNode(nodeId: String): Boolean {
            return query.isNotEmpty() && nodeId !in illuminatedIds
        }

        // Measure vertical or horizontal subtree span bottom-up with cycle protection
        val spanCache = mutableMapOf<String, Float>()
        fun measureSpan(node: NodeItem, depth: Int, isTopDown: Boolean, pathSeen: Set<String>): Float {
            spanCache[node.id]?.let { return it }
            val nextSeen = pathSeen + node.id
            val (w, h) = cardDimensions(node.p == "0" || depth == 0)
            val kids = visibleChildrenOf(node.id, nextSeen)
            val span = if (kids.isEmpty()) {
                if (isTopDown) w else h
            } else {
                val gap = if (isTopDown) TOPDOWN_COL_GAP else VERTICAL_SIBLING_GAP
                val kidsSum = kids.sumOf { measureSpan(it, depth + 1, isTopDown, nextSeen).toDouble() }.toFloat() +
                    gap * (kids.size - 1)
                max(if (isTopDown) w else h, kidsSum)
            }
            spanCache[node.id] = span
            return span
        }

        fun layoutHorizontalSubtree(
            node: NodeItem,
            centerX: Float,
            centerY: Float,
            side: Int, // +1 rightward, -1 leftward
            depth: Int,
            pillarId: String,
            parentPoint: MindMapLayoutPoint?,
            pathSeen: Set<String>
        ) {
            if (!visited.add(node.id)) return
            val nextSeen = pathSeen + node.id
            val (w, h) = cardDimensions(node.p == "0" || depth == 0)
            val directKidsCount = byParent[node.id].orEmpty().size
            val hiddenCount = if (node.id in collapsedBranchIds) countHiddenDescendants(node.id) else 0
            val point = MindMapLayoutPoint(
                id = node.id,
                label = node.n,
                emoji = node.e,
                kind = if (node.p == "0" || depth == 0) "pillar" else "skill",
                pillarId = pillarId,
                x = centerX,
                y = centerY,
                radius = max(w, h) / 2f,
                depth = depth,
                colorKey = pillarId,
                hexColor = node.color,
                parentId = parentPoint?.id,
                parentX = parentPoint?.x,
                parentY = parentPoint?.y,
                nodeItem = node,
                width = w,
                height = h,
                side = side,
                childCount = directKidsCount,
                hiddenDescendantCount = hiddenCount,
                isCollapsed = node.id in collapsedBranchIds,
                isMatched = node.id in matchedIds,
                isDimmed = isDimmedNode(node.id),
                isOnSelectedPath = node.id in selectedPathIds
            )
            if (!tryAddPoint(point)) return

            if (parentPoint != null) {
                val fromX = if (parentPoint.side == 0) {
                    parentPoint.x + (side * parentPoint.width / 2f)
                } else {
                    parentPoint.x + (side * parentPoint.width / 2f)
                }
                val toX = centerX - (side * w / 2f)
                val onPath = node.id in selectedPathIds && parentPoint.id in selectedPathIds
                outEdges.add(
                    MindMapEdge(
                        id = "hier_${parentPoint.id}_${node.id}",
                        fromId = parentPoint.id,
                        toId = node.id,
                        fromX = fromX,
                        fromY = parentPoint.y,
                        toX = toX,
                        toY = centerY,
                        kind = "hierarchy",
                        colorKey = pillarId,
                        side = side,
                        isHighlighted = onPath || node.id in matchedIds,
                        isDimmed = query.isNotEmpty() && node.id !in illuminatedIds
                    )
                )
            }

            val kids = visibleChildrenOf(node.id, nextSeen)
            if (kids.isEmpty()) return

            val totalSpan = kids.sumOf { measureSpan(it, depth + 1, isTopDown = false, nextSeen).toDouble() }.toFloat() +
                VERTICAL_SIBLING_GAP * (kids.size - 1)
            var cursorY = centerY - totalSpan / 2f
            kids.forEach { child ->
                val childSpan = measureSpan(child, depth + 1, isTopDown = false, nextSeen)
                val childY = cursorY + childSpan / 2f
                val (cw, _) = cardDimensions(false)
                val stepX = (w / 2f) + HORIZONTAL_LEVEL_GAP + (cw / 2f)
                val childX = centerX + side * stepX
                layoutHorizontalSubtree(child, childX, childY, side, depth + 1, pillarId, point, nextSeen)
                cursorY += childSpan + VERTICAL_SIBLING_GAP
            }
        }

        fun layoutTopDownSubtree(
            node: NodeItem,
            centerX: Float,
            centerY: Float,
            depth: Int,
            pillarId: String,
            parentPoint: MindMapLayoutPoint?,
            pathSeen: Set<String>
        ) {
            if (!visited.add(node.id)) return
            val nextSeen = pathSeen + node.id
            val (w, h) = cardDimensions(node.p == "0" || depth == 0)
            val directKidsCount = byParent[node.id].orEmpty().size
            val hiddenCount = if (node.id in collapsedBranchIds) countHiddenDescendants(node.id) else 0
            val point = MindMapLayoutPoint(
                id = node.id,
                label = node.n,
                emoji = node.e,
                kind = if (node.p == "0" || depth == 0) "pillar" else "skill",
                pillarId = pillarId,
                x = centerX,
                y = centerY,
                radius = max(w, h) / 2f,
                depth = depth,
                colorKey = pillarId,
                hexColor = node.color,
                parentId = parentPoint?.id,
                parentX = parentPoint?.x,
                parentY = parentPoint?.y,
                nodeItem = node,
                width = w,
                height = h,
                side = 0,
                childCount = directKidsCount,
                hiddenDescendantCount = hiddenCount,
                isCollapsed = node.id in collapsedBranchIds,
                isMatched = node.id in matchedIds,
                isDimmed = isDimmedNode(node.id),
                isOnSelectedPath = node.id in selectedPathIds
            )
            if (!tryAddPoint(point)) return

            if (parentPoint != null) {
                val fromY = parentPoint.y + (parentPoint.height / 2f)
                val toY = centerY - (h / 2f)
                val onPath = node.id in selectedPathIds && parentPoint.id in selectedPathIds
                outEdges.add(
                    MindMapEdge(
                        id = "hier_${parentPoint.id}_${node.id}",
                        fromId = parentPoint.id,
                        toId = node.id,
                        fromX = parentPoint.x,
                        fromY = fromY,
                        toX = centerX,
                        toY = toY,
                        kind = "hierarchy",
                        colorKey = pillarId,
                        side = 0,
                        isHighlighted = onPath || node.id in matchedIds,
                        isDimmed = query.isNotEmpty() && node.id !in illuminatedIds
                    )
                )
            }

            val kids = visibleChildrenOf(node.id, nextSeen)
            if (kids.isEmpty()) return

            val totalSpan = kids.sumOf { measureSpan(it, depth + 1, isTopDown = true, nextSeen).toDouble() }.toFloat() +
                TOPDOWN_COL_GAP * (kids.size - 1)
            var cursorX = centerX - totalSpan / 2f
            kids.forEach { child ->
                val childSpan = measureSpan(child, depth + 1, isTopDown = true, nextSeen)
                val childX = cursorX + childSpan / 2f
                val (_, ch) = cardDimensions(false)
                val childY = centerY + (h / 2f) + TOPDOWN_ROW_GAP + (ch / 2f)
                layoutTopDownSubtree(child, childX, childY, depth + 1, pillarId, point, nextSeen)
                cursorX += childSpan + TOPDOWN_COL_GAP
            }
        }

        val focusedBranch = focusedBranchId?.let { byId[it] }
        val isTopDown = viewMode == MindMapViewMode.RADIAL

        if (focusedBranch != null) {
            val pillarId = resolveRootPillarId(scoped, focusedBranch.id)
            if (isTopDown) {
                layoutTopDownSubtree(focusedBranch, 0f, 0f, 0, pillarId, null, emptySet())
            } else {
                layoutHorizontalSubtree(focusedBranch, 0f, 0f, side = 1, depth = 0, pillarId = pillarId, parentPoint = null, pathSeen = emptySet())
            }
        } else {
            var roots = byParent["0"].orEmpty()
            if (query.isNotEmpty()) {
                roots = roots.filter { it.id in illuminatedIds || it.id in matchedIds }
            }
            val singlePillar = if (rootPillarId != "all") roots.firstOrNull { it.id == rootPillarId } else null

            if (singlePillar != null) {
                if (isTopDown) {
                    layoutTopDownSubtree(singlePillar, 0f, 0f, 0, singlePillar.id, null, emptySet())
                } else {
                    layoutHorizontalSubtree(singlePillar, 0f, 0f, side = 1, depth = 0, pillarId = singlePillar.id, parentPoint = null, pathSeen = emptySet())
                }
            } else {
                val centerPoint = MindMapLayoutPoint(
                    id = "cairn_architecture_root",
                    label = "Cairn",
                    emoji = "🪨",
                    kind = "center",
                    pillarId = "body",
                    x = 0f,
                    y = 0f,
                    radius = CENTER_CARD_W / 2f,
                    depth = 0,
                    colorKey = "body",
                    width = CENTER_CARD_W,
                    height = CENTER_CARD_H,
                    side = 0,
                    childCount = roots.size,
                    isOnSelectedPath = selectedNodeId != null
                )
                tryAddPoint(centerPoint)

                if (isTopDown) {
                    val totalW = if (roots.isEmpty()) 0f else {
                        roots.sumOf { measureSpan(it, 1, isTopDown = true, emptySet()).toDouble() }.toFloat() +
                            TOPDOWN_COL_GAP * (roots.size - 1)
                    }
                    var cursorX = -totalW / 2f
                    val rootY = (CENTER_CARD_H / 2f) + TOPDOWN_ROW_GAP + (PILLAR_CARD_H / 2f)
                    roots.forEach { pillar ->
                        val span = measureSpan(pillar, 1, isTopDown = true, emptySet())
                        val px = cursorX + span / 2f
                        layoutTopDownSubtree(pillar, px, rootY, depth = 1, pillarId = pillar.id, parentPoint = centerPoint, pathSeen = emptySet())
                        cursorX += span + TOPDOWN_COL_GAP
                    }
                } else {
                    // Balanced split-spine constellation: even pillars rightward, odd pillars leftward
                    val rightRoots = mutableListOf<NodeItem>()
                    val leftRoots = mutableListOf<NodeItem>()
                    var rightLoad = 0f
                    var leftLoad = 0f
                    roots.forEach { pillar ->
                        val span = measureSpan(pillar, 1, isTopDown = false, emptySet())
                        if (rightLoad <= leftLoad) {
                            rightRoots += pillar
                            rightLoad += span + VERTICAL_SIBLING_GAP
                        } else {
                            leftRoots += pillar
                            leftLoad += span + VERTICAL_SIBLING_GAP
                        }
                    }

                    val rightSpan = if (rightRoots.isEmpty()) 0f else {
                        rightRoots.sumOf { measureSpan(it, 1, isTopDown = false, emptySet()).toDouble() }.toFloat() +
                            VERTICAL_SIBLING_GAP * (rightRoots.size - 1)
                    }
                    var rCursorY = -rightSpan / 2f
                    val rightPillarX = (CENTER_CARD_W / 2f) + HORIZONTAL_LEVEL_GAP + (PILLAR_CARD_W / 2f)
                    rightRoots.forEach { pillar ->
                        val span = measureSpan(pillar, 1, isTopDown = false, emptySet())
                        val py = rCursorY + span / 2f
                        layoutHorizontalSubtree(pillar, rightPillarX, py, side = 1, depth = 1, pillarId = pillar.id, parentPoint = centerPoint, pathSeen = emptySet())
                        rCursorY += span + VERTICAL_SIBLING_GAP
                    }

                    val leftSpan = if (leftRoots.isEmpty()) 0f else {
                        leftRoots.sumOf { measureSpan(it, 1, isTopDown = false, emptySet()).toDouble() }.toFloat() +
                            VERTICAL_SIBLING_GAP * (leftRoots.size - 1)
                    }
                    var lCursorY = -leftSpan / 2f
                    val leftPillarX = -((CENTER_CARD_W / 2f) + HORIZONTAL_LEVEL_GAP + (PILLAR_CARD_W / 2f))
                    leftRoots.forEach { pillar ->
                        val span = measureSpan(pillar, 1, isTopDown = false, emptySet())
                        val py = lCursorY + span / 2f
                        layoutHorizontalSubtree(pillar, leftPillarX, py, side = -1, depth = 1, pillarId = pillar.id, parentPoint = centerPoint, pathSeen = emptySet())
                        lCursorY += span + VERTICAL_SIBLING_GAP
                    }
                }
            }
        }

        // Novak Cross-Links connecting concepts across separate branches
        val positionedById = outPoints.associateBy { it.id }
        habitStacks.forEach { link ->
            val src = positionedById[link.triggerHabitId] ?: return@forEach
            val dst = positionedById[link.followUpHabitId] ?: return@forEach
            val srcSelected = selectedNodeId != null && (src.id == selectedNodeId || dst.id == selectedNodeId)
            outEdges.add(
                MindMapEdge(
                    id = "rel_${link.triggerHabitId}_${link.followUpHabitId}",
                    fromId = src.id,
                    toId = dst.id,
                    fromX = src.x,
                    fromY = src.y - (src.height / 2f),
                    toX = dst.x,
                    toY = dst.y - (dst.height / 2f),
                    kind = "relationship",
                    label = link.promptMessage.ifBlank { "Supports" },
                    colorKey = src.pillarId,
                    isHighlighted = srcSelected,
                    isDimmed = query.isNotEmpty() && !srcSelected && (src.id !in illuminatedIds && dst.id !in illuminatedIds)
                )
            )
        }

        return MindMapLayoutResult(
            nodes = outPoints,
            edges = outEdges,
            totalVisibleNodes = totalVisibleCount,
            isClippedForSafety = clipped
        )
    }

    /**
     * Preserved entry signature delegating directly to the new collision-free
     * Concept Architecture Constellation layout engine.
     */
    fun computeOrbitalLayout(
        nodes: List<NodeItem>,
        habitStacks: List<HabitStackLink> = emptyList(),
        viewMode: MindMapViewMode = MindMapViewMode.CANVAS,
        rootPillarId: String = "all",
        focusedBranchId: String? = null,
        searchQuery: String = "",
        includeArchived: Boolean = false,
        maxCanvasNodes: Int = MAX_CANVAS_NODES
    ): MindMapLayoutResult = computeConstellationLayout(
        nodes = nodes,
        habitStacks = habitStacks,
        viewMode = viewMode,
        rootPillarId = rootPillarId,
        focusedBranchId = focusedBranchId,
        searchQuery = searchQuery,
        includeArchived = includeArchived,
        maxCanvasNodes = maxCanvasNodes
    )

    fun computeFitToView(
        points: List<MindMapLayoutPoint>,
        viewportWidthPx: Float = 960f,
        viewportHeightPx: Float = 600f,
        paddingPx: Float = 64f
    ): MindMapViewportTransform {
        val finitePoints = points.filter { it.x.isFinite() && it.y.isFinite() }
        if (finitePoints.isEmpty()) {
            return MindMapViewportTransform(zoom = 1f, panX = 0f, panY = 0f)
        }
        val safeVw = if (viewportWidthPx.isFinite() && viewportWidthPx > 0f) viewportWidthPx else 960f
        val safeVh = if (viewportHeightPx.isFinite() && viewportHeightPx > 0f) viewportHeightPx else 600f
        val safePad = if (paddingPx.isFinite() && paddingPx >= 0f) paddingPx else 64f

        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        finitePoints.forEach { pt ->
            val halfW = max(if (pt.width.isFinite()) pt.width / 2f else 0f, if (pt.radius.isFinite()) pt.radius else 0f)
            val halfH = max(if (pt.height.isFinite()) pt.height / 2f else 0f, if (pt.radius.isFinite()) pt.radius else 0f)
            if (pt.x - halfW < minX) minX = pt.x - halfW
            if (pt.x + halfW > maxX) maxX = pt.x + halfW
            if (pt.y - halfH < minY) minY = pt.y - halfH
            if (pt.y + halfH > maxY) maxY = pt.y + halfH
        }

        val boxW = max(220f, maxX - minX + safePad * 2f)
        val boxH = max(180f, maxY - minY + safePad * 2f)
        val rawZoom = min(safeVw / boxW, safeVh / boxH)
        val clampedZoom = if (rawZoom.isFinite()) rawZoom.coerceIn(0.42f, 1.8f) else 1f
        val roundedZoom = (clampedZoom * 100f).roundToInt() / 100f
        val centerX = (minX + maxX) / 2f
        val centerY = (minY + maxY) / 2f
        return MindMapViewportTransform(
            zoom = roundedZoom,
            panX = (-centerX * roundedZoom),
            panY = (-centerY * roundedZoom)
        )
    }

    fun computeCenterOnNode(
        points: List<MindMapLayoutPoint>,
        targetId: String,
        currentZoom: Float,
        minZoom: Float = 0.85f
    ): MindMapViewportTransform? {
        val hit = points.firstOrNull { it.id == targetId && it.x.isFinite() && it.y.isFinite() } ?: return null
        val safeCurZoom = if (currentZoom.isFinite()) currentZoom else 1f
        val safeMinZoom = if (minZoom.isFinite()) minZoom else 0.85f
        val nextZoom = max(safeMinZoom, safeCurZoom).coerceIn(0.42f, 2.2f)
        val roundedZoom = (nextZoom * 100f).roundToInt() / 100f
        return MindMapViewportTransform(
            zoom = roundedZoom,
            panX = -hit.x * roundedZoom,
            panY = -hit.y * roundedZoom
        )
    }

    fun computeStats(
        nodes: List<NodeItem>,
        habitStacks: List<HabitStackLink>,
        ev: List<EventRecord>,
        todayStr: String
    ): MindMapStats {
        val active = nodes.filterNot(::isArchived)
        val activeIds = active.map { it.id }.toSet()
        val roots = active.count { it.p == "0" }
        val archived = nodes.count(::isArchived)
        val relCount = habitStacks.count { it.triggerHabitId in activeIds && it.followUpHabitId in activeIds }
        val doneIds = ev.asSequence().filter { it.d == todayStr && it.c > 0 }.map { it.n }.toSet()
        val doneToday = active.count { it.p != "0" && it.id in doneIds }
        return MindMapStats(
            rootCount = roots,
            activeNodeCount = active.size,
            archivedCount = archived,
            relationshipCount = relCount,
            doneTodayCount = doneToday
        )
    }

    private fun sortChildren(list: List<NodeItem>, parentId: String): List<NodeItem> {
        return list.sortedWith { a, b ->
            if (parentId == "0") {
                if (a.id == "unassigned") return@sortedWith 1
                if (b.id == "unassigned") return@sortedWith -1
            }
            val orderDiff = (a.order ?: Int.MAX_VALUE).compareTo(b.order ?: Int.MAX_VALUE)
            if (orderDiff != 0) orderDiff else a.n.lowercase().compareTo(b.n.lowercase())
        }
    }

    private fun buildUniqueId(existing: List<NodeItem>, base: String): String {
        val taken = existing.map { it.id }.toSet()
        if (base !in taken) return base
        var suffix = 1
        while ("${base}_$suffix" in taken) {
            suffix++
        }
        return "${base}_$suffix"
    }
}
