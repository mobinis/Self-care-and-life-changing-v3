package com.selfcarehero.nativeapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.selfcarehero.nativeapp.domain.MindMapEngine
import com.selfcarehero.nativeapp.domain.MindMapViewMode
import com.selfcarehero.nativeapp.domain.NodeItem
import java.io.File

class MindMapParityTest {

    private fun seedHierarchy(): List<NodeItem> = listOf(
        NodeItem(id = "learn", p = "0", e = "📚", n = "Learn", k = "check", g = 1, color = "#6E5A8A", order = 1),
        NodeItem(id = "build", p = "0", e = "🛠️", n = "Build", k = "check", g = 1, color = "#B86A36", order = 2),
        NodeItem(id = "k_sys", p = "learn", e = "🧠", n = "Systems Thinking", k = "check", g = 1, masteryLevel = 6, order = 1),
        NodeItem(id = "k_sub", p = "k_sys", e = "🔁", n = "Feedback Loops", k = "check", g = 1, masteryLevel = 4, note = "Causal loop diagrams", order = 1),
        NodeItem(id = "k_deep", p = "k_sub", e = "⚡", n = "Delay Compensation", k = "check", g = 1, masteryLevel = 3, order = 1),
        NodeItem(id = "b_app", p = "build", e = "📱", n = "Android Architecture", k = "check", g = 1, masteryLevel = 7, order = 1)
    )

    @Test
    fun `root pillar and multi-level child creation preserve hierarchy and validate blank or long titles`() {
        val initial = seedHierarchy()
        val blankCheck = MindMapEngine.validateNodeTitle("   ")
        assertFalse(blankCheck.valid)

        val tooLongCheck = MindMapEngine.validateNodeTitle("a".repeat(MindMapEngine.MAX_TITLE_LENGTH + 1))
        assertFalse(tooLongCheck.valid)

        val (withRoot, root) = MindMapEngine.createRootPillar(
            nodes = initial,
            title = "Craft",
            emoji = "🎨",
            colorHex = "#3D7A5A",
            nowMs = 1000L
        )
        assertNotNull(root)
        assertEquals("0", root!!.p)
        assertEquals("Craft", root.n)

        val (withChild, child) = MindMapEngine.addChildNode(
            nodes = withRoot,
            parentId = "k_deep",
            title = "State Machines",
            emoji = "⚙️",
            nature = "technique",
            importance = "high",
            masteryLevel = 5,
            nowMs = 2000L
        )
        assertNotNull(child)
        assertEquals("k_deep", child!!.p)
        assertEquals("learn", MindMapEngine.resolveRootPillarId(withChild, child.id))
        val breadcrumb = MindMapEngine.buildParentBreadcrumb(withChild, child.id)
        assertEquals("Learn › Systems Thinking › Feedback Loops › Delay Compensation", breadcrumb)
    }

    @Test
    fun `editing node metadata updates fields while preserving id parent and order`() {
        val initial = seedHierarchy()
        val (updated, validation) = MindMapEngine.updateNodeDetails(
            nodes = initial,
            nodeId = "k_sub",
            title = "Causal Feedback Loops",
            emoji = "🔄",
            nature = "concept",
            importance = "critical",
            whyLearn = "Spot leverage points early",
            lifeBenefits = "Better long-horizon judgment",
            targetDeadline = "2026-12-31",
            ifThenAnchor = "After reading a spec, draw the loop",
            masteryLevel = 8
        )
        assertTrue(validation.valid)
        val node = updated.first { it.id == "k_sub" }
        assertEquals("k_sys", node.p)
        assertEquals(1, node.order)
        assertEquals("Causal Feedback Loops", node.n)
        assertEquals("🔄", node.e)
        assertEquals("concept", node.nature)
        assertEquals("critical", node.importance)
        assertEquals(8, node.masteryLevel)
        assertEquals("Spot leverage points early", node.whyLearn)
    }

    @Test
    fun `cycle-safe reparenting prevents moving into self or descendants and allows valid moves`() {
        val initial = seedHierarchy()

        val selfMove = MindMapEngine.canMoveNodeToParent(initial, "k_sys", "k_sys")
        assertFalse(selfMove.valid)

        val cycleMove = MindMapEngine.canMoveNodeToParent(initial, "k_sys", "k_deep")
        assertFalse(cycleMove.valid)

        val (afterMove, result) = MindMapEngine.moveNodeToParent(initial, "k_sub", "build")
        assertTrue(result.valid)
        assertEquals("build", afterMove.first { it.id == "k_sub" }.p)
        assertEquals("build", MindMapEngine.resolveRootPillarId(afterMove, "k_deep"))

        val validTargets = MindMapEngine.listValidMoveTargets(initial, "k_sys").map { it.id }.toSet()
        assertFalse("k_sys" in validTargets)
        assertFalse("k_sub" in validTargets)
        assertFalse("k_deep" in validTargets)
        assertTrue("build" in validTargets)
    }

    @Test
    fun `sibling reordering swaps adjacent active siblings deterministically`() {
        val nodes = listOf(
            NodeItem(id = "p", p = "0", e = "📚", n = "Learn", k = "check", g = 1, order = 1),
            NodeItem(id = "c1", p = "p", e = "1️⃣", n = "Alpha", k = "check", g = 1, order = 1),
            NodeItem(id = "c2", p = "p", e = "2️⃣", n = "Beta", k = "check", g = 1, order = 2)
        )
        val reordered = MindMapEngine.reorderSibling(nodes, "c2", "up")
        assertEquals(1, reordered.first { it.id == "c2" }.order)
        assertEquals(2, reordered.first { it.id == "c1" }.order)
    }

    @Test
    fun `relationship links avoid duplicates and archive or delete subtree cleanly`() {
        val initial = seedHierarchy()
        val (links1, res1) = MindMapEngine.createRelationship(
            nodes = initial,
            existingLinks = emptyList(),
            sourceId = "k_sys",
            targetId = "b_app",
            relationLabel = "Prerequisite for"
        )
        assertTrue(res1.valid)
        assertEquals(1, links1.size)

        val (_, dupRes) = MindMapEngine.createRelationship(
            nodes = initial,
            existingLinks = links1,
            sourceId = "k_sys",
            targetId = "b_app",
            relationLabel = "Supports"
        )
        assertFalse(dupRes.valid)

        val relsForTarget = MindMapEngine.getRelationshipsForNode("b_app", initial, links1)
        assertEquals(1, relsForTarget.size)
        assertEquals("incoming", relsForTarget.first().direction)
        assertEquals("Prerequisite for", relsForTarget.first().relationLabel)

        val (archivedNodes, archivedCount) = MindMapEngine.archiveNodeSubtree(initial, "k_sys", archived = true)
        assertEquals(3, archivedCount)
        assertTrue(archivedNodes.first { it.id == "k_deep" }.isArchived == true)

        val (restoredNodes, restoredCount) = MindMapEngine.archiveNodeSubtree(archivedNodes, "k_sys", archived = false)
        assertEquals(3, restoredCount)
        assertFalse(restoredNodes.first { it.id == "k_deep" }.isArchived == true)

        val deleted = MindMapEngine.deleteNodeSubtree(initial, links1, "k_sys")
        assertTrue(deleted.validation.valid)
        assertEquals(3, deleted.affectedCount)
        assertTrue(deleted.nodes.none { it.id in setOf("k_sys", "k_sub", "k_deep") })
        assertTrue(deleted.habitStacks.isEmpty())
    }

    @Test
    fun `outline tree search keeps matching nodes with ancestor context and handles empty states`() {
        val initial = seedHierarchy()
        val matched = MindMapEngine.buildOutlineTree(initial, searchQuery = "Causal loop")
        assertEquals(1, matched.size)
        assertEquals("learn", matched.first().node.id)
        assertEquals("k_sub", matched.first().children.first().children.first().node.id)

        val none = MindMapEngine.buildOutlineTree(initial, searchQuery = "nonexistent_term_xyz")
        assertTrue(none.isEmpty())
        assertNull(MindMapEngine.computeCenterOnNode(emptyList(), "missing", 1f))
    }

    @Test
    fun `orbital layout handles 180 nodes safely without crash and computes valid fit transform`() {
        val nodes = mutableListOf(
            NodeItem(id = "learn", p = "0", e = "📚", n = "Learn", k = "check", g = 1, order = 1),
            NodeItem(id = "build", p = "0", e = "🛠️", n = "Build", k = "check", g = 1, order = 2),
            NodeItem(id = "body", p = "0", e = "💪", n = "Body", k = "check", g = 1, order = 3)
        )
        for (i in 1..177) {
            val parent = when (i % 3) {
                0 -> "learn"
                1 -> "build"
                else -> "body"
            }
            nodes.add(
                NodeItem(
                    id = "n_$i",
                    p = parent,
                    e = "🌱",
                    n = "Skill $i",
                    k = "check",
                    g = 1,
                    masteryLevel = i % 11,
                    order = i
                )
            )
        }
        val layout = MindMapEngine.computeOrbitalLayout(
            nodes = nodes,
            viewMode = MindMapViewMode.CANVAS
        )
        assertTrue(layout.isClippedForSafety)
        assertEquals(MindMapEngine.MAX_CANVAS_NODES, layout.nodes.size)
        layout.nodes.forEach { pt ->
            assertFalse(pt.x.isNaN() || pt.y.isNaN())
            assertTrue(pt.radius > 0f)
        }

        val fit = MindMapEngine.computeFitToView(layout.nodes, viewportWidthPx = 1080f, viewportHeightPx = 640f)
        assertTrue(fit.zoom in 0.42f..1.8f)
        assertFalse(fit.panX.isNaN() || fit.panY.isNaN())
    }

    @Test
    fun `mind map engine stays pure kotlin and mind map screen follows Ink and Ember contrast tokens`() {
        val root = findProjectRoot()
        val engineText = File(root, "app/src/main/java/com/selfcarehero/nativeapp/domain/MindMapEngine.kt").readText()
        assertFalse(engineText.contains("import android."))
        assertFalse(engineText.contains("import androidx."))

        val uiText = File(root, "app/src/main/java/com/selfcarehero/nativeapp/ui/screens/MindMapSection.kt").readText()
        assertFalse(uiText.contains("Color.White"))
        assertFalse(uiText.contains("Color(0x"))
        assertFalse(uiText.contains("FontWeight.Black"))
        assertFalse(uiText.contains("\"BloomQuest\""))
        assertFalse(uiText.contains("\"Sanctuary\""))
    }

    @Test
    fun `constellation layout guarantees zero card overlaps in split spine and top down modes`() {
        val initial = seedHierarchy()
        listOf(MindMapViewMode.CANVAS, MindMapViewMode.RADIAL).forEach { mode ->
            val layout = MindMapEngine.computeConstellationLayout(
                nodes = initial,
                viewMode = mode
            )
            val boxes = layout.nodes
            for (i in boxes.indices) {
                for (j in (i + 1) until boxes.size) {
                    val a = boxes[i]
                    val b = boxes[j]
                    val overlapX = kotlin.math.abs(a.x - b.x) < (a.width + b.width) / 2f - 0.5f
                    val overlapY = kotlin.math.abs(a.y - b.y) < (a.height + b.height) / 2f - 0.5f
                    assertFalse("Overlap detected between ${a.id} and ${b.id} in $mode", overlapX && overlapY)
                }
            }
        }

        val collapsed = MindMapEngine.computeConstellationLayout(
            nodes = initial,
            collapsedBranchIds = setOf("k_sys")
        )
        assertTrue(collapsed.nodes.none { it.id == "k_sub" || it.id == "k_deep" })
        assertEquals(2, collapsed.nodes.first { it.id == "k_sys" }.hiddenDescendantCount)
    }

    private fun findProjectRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(6) {
            if (File(dir, "app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()) return dir
            val nativeSub = File(dir, "native")
            if (File(nativeSub, "app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()) return nativeSub
            dir = dir.parentFile ?: return dir
        }
        return File(".").absoluteFile
    }
}
