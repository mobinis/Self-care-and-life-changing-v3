package com.selfcarehero.nativeapp.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class MindMapViewMode(val id: String, val label: String) {
    OUTLINE("outline", "Outline Tree"),
    CANVAS("canvas", "2D Orbital Canvas"),
    RADIAL("radial", "Radial Orbit");

    companion object {
        fun fromId(raw: String?): MindMapViewMode {
            val normalized = raw?.trim()?.lowercase()
            return when (normalized) {
                "tree", "outline" -> OUTLINE
                "radial" -> RADIAL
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
    val kind: String, // "center" | "pillar" | "skill"
    val pillarId: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val depth: Int,
    val colorKey: String,
    val hexColor: String? = null,
    val parentId: String? = null,
    val parentX: Float? = null,
    val parentY: Float? = null,
    val nodeItem: NodeItem? = null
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
    val colorKey: String = "body"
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

object MindMapEngine {

    const val MAX_TITLE_LENGTH = 80
    const val MAX_CANVAS_NODES = 160

    val DEFAULT_RELATION_LABELS = listOf(
        "Supports",
        "Stacks into",
        "Prerequisite for",
        "Reinforces"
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
            val cur = stack.removeFirst()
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
        var guard = 0
        while (cur.p != "0" && guard < 120) {
            val parent = byId[cur.p] ?: break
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
        val id = buildUniqueId(nodes, "pillar_${nowMs}_${kotlin.math.abs(cleanTitle.hashCode()) % 1000}")
        val created = NodeItem(
            id = id,
            p = "0",
            e = emoji.trim().ifBlank { "🌿" }.take(4),
            n = cleanTitle,
            k = "check",
            g = 1,
            nature = "skill",
            importance = "high",
            color = colorHex?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_ROOT_COLORS[activeRoots.size % DEFAULT_ROOT_COLORS.size],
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
        val id = buildUniqueId(nodes, "node_${nowMs}_${kotlin.math.abs(cleanTitle.hashCode()) % 1000}")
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

    fun computeOrbitalLayout(
        nodes: List<NodeItem>,
        habitStacks: List<HabitStackLink> = emptyList(),
        viewMode: MindMapViewMode = MindMapViewMode.CANVAS,
        rootPillarId: String = "all",
        focusedBranchId: String? = null,
        searchQuery: String = "",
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
        val matchedIds = if (query.isEmpty()) null else findMatchingNodeIds(scoped, query, includeArchived = true)
        val visibleBranchIds = mutableSetOf<String>()
        if (matchedIds != null) {
            matchedIds.forEach { id ->
                visibleBranchIds.add(id)
                visibleBranchIds.addAll(collectAncestorIds(scoped, id))
            }
        }

        val filtered = if (matchedIds != null) {
            scoped.filter { it.id in visibleBranchIds || it.p in matchedIds }
        } else {
            scoped
        }

        val byId = filtered.associateBy { it.id }
        val byParent = filtered.groupBy { it.p }.mapValues { (parentId, list) ->
            sortChildren(list, parentId)
        }

        val outPoints = mutableListOf<MindMapLayoutPoint>()
        val outEdges = mutableListOf<MindMapEdge>()
        val visited = mutableSetOf<String>()
        val safeCap = max(12, maxCanvasNodes)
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

        fun placeDescendants(
            parentNode: NodeItem,
            parentX: Float,
            parentY: Float,
            baseAngle: Double,
            sectorSpan: Double,
            pillarId: String,
            depth: Int
        ) {
            val kids = byParent[parentNode.id].orEmpty().filter { it.id !in visited }
            if (kids.isEmpty()) return

            val count = kids.size
            val effectiveSpan = if (depth == 1 && sectorSpan >= PI * 1.9) {
                PI * 2.0
            } else {
                min(PI * 1.45, max(sectorSpan, count * 0.28))
            }
            val fullCircle = effectiveSpan >= PI * 1.99
            val step = when {
                fullCircle -> effectiveSpan / count
                count > 1 -> effectiveSpan / (count - 1)
                else -> 0.0
            }
            val startAngle = if (fullCircle) -PI / 2.0 else baseAngle - effectiveSpan / 2.0

            val crowdExpand = min(110f, max(0, count - 4) * 11f)
            kids.forEachIndexed { idx, child ->
                if (!visited.add(child.id)) return@forEachIndexed
                val angle = if (count == 1 && !fullCircle) baseAngle else startAngle + idx * step
                val ringBase = when {
                    depth == 1 && fullCircle -> (if (viewMode == MindMapViewMode.RADIAL) 170f else 185f) + crowdExpand + (idx % 2) * 54f
                    depth == 1 -> (if (viewMode == MindMapViewMode.RADIAL) 132f else 148f) + (crowdExpand * 0.65f) + (idx % 2) * 44f
                    else -> 104f + min(52f, count * 8f) + (idx % 2) * 32f
                }
                val mastery = (child.masteryLevel ?: 5).coerceIn(0, 10)
                val dist = ringBase + (mastery * 1.4f)
                val cx = parentX + (dist * cos(angle)).toFloat()
                val cy = parentY + (dist * sin(angle)).toFloat()
                val radius = max(16f, (24f - (depth - 1) * 3f) + mastery * 0.55f)

                val added = tryAddPoint(
                    MindMapLayoutPoint(
                        id = child.id,
                        label = child.n,
                        emoji = child.e,
                        kind = "skill",
                        pillarId = pillarId,
                        x = cx,
                        y = cy,
                        radius = radius,
                        depth = depth,
                        colorKey = pillarId,
                        hexColor = child.color,
                        parentId = parentNode.id,
                        parentX = parentX,
                        parentY = parentY,
                        nodeItem = child
                    )
                )
                if (added) {
                    outEdges.add(
                        MindMapEdge(
                            id = "hier_${parentNode.id}_${child.id}",
                            fromId = parentNode.id,
                            toId = child.id,
                            fromX = parentX,
                            fromY = parentY,
                            toX = cx,
                            toY = cy,
                            kind = "hierarchy",
                            colorKey = pillarId
                        )
                    )
                    val subSpan = max(0.45, effectiveSpan / max(1, count) * 0.9)
                    placeDescendants(child, cx, cy, angle, subSpan, pillarId, depth + 1)
                }
            }
        }

        val focusedBranch = focusedBranchId?.let { byId[it] }
        if (focusedBranch != null) {
            val pillarId = resolveRootPillarId(scoped, focusedBranch.id)
            visited.add(focusedBranch.id)
            tryAddPoint(
                MindMapLayoutPoint(
                    id = focusedBranch.id,
                    label = focusedBranch.n,
                    emoji = focusedBranch.e,
                    kind = if (focusedBranch.p == "0") "pillar" else "skill",
                    pillarId = pillarId,
                    x = 0f,
                    y = 0f,
                    radius = 38f,
                    depth = 0,
                    colorKey = pillarId,
                    hexColor = focusedBranch.color,
                    nodeItem = focusedBranch
                )
            )
            placeDescendants(focusedBranch, 0f, 0f, 0.0, PI * 2.0, pillarId, 1)
        } else {
            val roots = byParent["0"].orEmpty()
            val singlePillar = if (rootPillarId != "all") roots.firstOrNull { it.id == rootPillarId } else null

            if (singlePillar != null) {
                visited.add(singlePillar.id)
                tryAddPoint(
                    MindMapLayoutPoint(
                        id = singlePillar.id,
                        label = singlePillar.n,
                        emoji = singlePillar.e,
                        kind = "pillar",
                        pillarId = singlePillar.id,
                        x = 0f,
                        y = 0f,
                        radius = 38f,
                        depth = 0,
                        colorKey = singlePillar.id,
                        hexColor = singlePillar.color,
                        nodeItem = singlePillar
                    )
                )
                placeDescendants(singlePillar, 0f, 0f, 0.0, PI * 2.0, singlePillar.id, 1)
            } else {
                tryAddPoint(
                    MindMapLayoutPoint(
                        id = "sanctuary_core",
                        label = "Cairn",
                        emoji = "🪨",
                        kind = "center",
                        pillarId = "body",
                        x = 0f,
                        y = 0f,
                        radius = 34f,
                        depth = 0,
                        colorKey = "body"
                    )
                )

                val pCount = max(1, roots.size)
                val pillarRadius = (if (viewMode == MindMapViewMode.RADIAL) 136f else 156f) + min(70f, max(0, pCount - 6) * 14f)
                val step = (2.0 * PI) / pCount
                val sectorSpan = min(PI * 0.48, (PI * 1.72) / pCount)

                roots.forEachIndexed { idx, pillar ->
                    if (!visited.add(pillar.id)) return@forEachIndexed
                    val angle = idx * step - PI / 2.0
                    val px = (pillarRadius * cos(angle)).toFloat()
                    val py = (pillarRadius * sin(angle)).toFloat()
                    val added = tryAddPoint(
                        MindMapLayoutPoint(
                            id = pillar.id,
                            label = pillar.n,
                            emoji = pillar.e,
                            kind = "pillar",
                            pillarId = pillar.id,
                            x = px,
                            y = py,
                            radius = 28f,
                            depth = 1,
                            colorKey = pillar.id,
                            hexColor = pillar.color,
                            parentId = "sanctuary_core",
                            parentX = 0f,
                            parentY = 0f,
                            nodeItem = pillar
                        )
                    )
                    if (added) {
                        outEdges.add(
                            MindMapEdge(
                                id = "hier_core_${pillar.id}",
                                fromId = "sanctuary_core",
                                toId = pillar.id,
                                fromX = 0f,
                                fromY = 0f,
                                toX = px,
                                toY = py,
                                kind = "hierarchy",
                                colorKey = pillar.id
                            )
                        )
                        placeDescendants(pillar, px, py, angle, sectorSpan, pillar.id, 1)
                    }
                }
            }
        }

        // Cross-node relationship edges between currently visible layout nodes
        val positionedById = outPoints.associateBy { it.id }
        habitStacks.forEach { link ->
            val src = positionedById[link.triggerHabitId] ?: return@forEach
            val dst = positionedById[link.followUpHabitId] ?: return@forEach
            outEdges.add(
                MindMapEdge(
                    id = "rel_${link.triggerHabitId}_${link.followUpHabitId}",
                    fromId = src.id,
                    toId = dst.id,
                    fromX = src.x,
                    fromY = src.y,
                    toX = dst.x,
                    toY = dst.y,
                    kind = "relationship",
                    label = link.promptMessage.ifBlank { "Supports" },
                    colorKey = src.pillarId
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

    fun computeFitToView(
        points: List<MindMapLayoutPoint>,
        viewportWidthPx: Float = 960f,
        viewportHeightPx: Float = 600f,
        paddingPx: Float = 72f
    ): MindMapViewportTransform {
        if (points.isEmpty()) {
            return MindMapViewportTransform(zoom = 1f, panX = 0f, panY = 0f)
        }
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        points.forEach { pt ->
            val r = pt.radius + 16f
            if (pt.x - r < minX) minX = pt.x - r
            if (pt.x + r > maxX) maxX = pt.x + r
            if (pt.y - r < minY) minY = pt.y - r
            if (pt.y + r > maxY) maxY = pt.y + r
        }

        val boxW = max(140f, maxX - minX + paddingPx * 2f)
        val boxH = max(140f, maxY - minY + paddingPx * 2f)
        val rawZoom = min(viewportWidthPx / boxW, viewportHeightPx / boxH)
        val clampedZoom = rawZoom.coerceIn(0.42f, 1.8f)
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
        minZoom: Float = 0.9f
    ): MindMapViewportTransform? {
        val hit = points.firstOrNull { it.id == targetId } ?: return null
        val nextZoom = max(minZoom, currentZoom).coerceIn(0.45f, 2.5f)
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
