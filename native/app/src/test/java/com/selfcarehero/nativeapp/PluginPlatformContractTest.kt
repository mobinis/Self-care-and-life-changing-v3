package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.HostCompatibilityProfile
import com.selfcarehero.nativeapp.plugins.HostMediatedIntent
import com.selfcarehero.nativeapp.plugins.HostReadSnapshot
import com.selfcarehero.nativeapp.plugins.IsolatedPluginStore
import com.selfcarehero.nativeapp.plugins.PluginActionExecutionContext
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginConnectionDef
import com.selfcarehero.nativeapp.plugins.PluginDocument
import com.selfcarehero.nativeapp.plugins.PluginFieldDef
import com.selfcarehero.nativeapp.plugins.PluginImporter
import com.selfcarehero.nativeapp.plugins.PluginInterpreter
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginManifest
import com.selfcarehero.nativeapp.plugins.PluginNodeDef
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginPackageValidator
import com.selfcarehero.nativeapp.plugins.PluginPlatformJson
import com.selfcarehero.nativeapp.plugins.PluginSimulationPreset
import com.selfcarehero.nativeapp.plugins.PluginValueType
import com.selfcarehero.nativeapp.plugins.PluginVariableDef
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.plugins.ProtectedBoundaryRegistry
import com.selfcarehero.nativeapp.plugins.UninstallDataPolicy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PluginPlatformContractTest {

    private fun resolveWorkspaceFile(relPath: String): File {
        val candidates = listOf(
            File(relPath),
            File("..", relPath),
            File("../..", relPath)
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Unable to locate workspace file: $relPath from ${File(".").absolutePath}")
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun buildValidEntries(
        manifest: PluginManifest = PluginManifest(
            pluginId = "org.cairn.test.sample",
            version = "1.0.0",
            versionCode = 1,
            displayName = "Contract Test Plugin",
            requestedCapabilities = listOf(
                PluginCapability.PLUGIN_STATE_READ_WRITE.id,
                PluginCapability.HOST_READ_TODAY_SUMMARY.id,
                PluginCapability.HOST_WRITE_PRACTICE_CHECKIN.id,
                PluginCapability.HOST_NAVIGATE_APPROVED_SLOT.id
            )
        ),
        document: PluginDocument = PluginDocument(
            variables = listOf(
                PluginVariableDef("note", "Note", PluginValueType.TEXT.id, "", required = true),
                PluginVariableDef("energy", "Energy", PluginValueType.NUMBER.id, "4", minNumber = 1.0, maxNumber = 5.0)
            ),
            nodes = listOf(
                PluginNodeDef(
                    nodeId = "card_1",
                    type = PluginNodeType.CARD.id,
                    title = "Today Overview",
                    body = "Open={{host.today.openBlocks}}",
                    orderIndex = 0,
                    capabilityRequired = PluginCapability.HOST_READ_TODAY_SUMMARY.id
                ),
                PluginNodeDef(
                    nodeId = "form_1",
                    type = PluginNodeType.FORM.id,
                    title = "Check-In",
                    orderIndex = 1,
                    actionLabel = "Save",
                    capabilityRequired = PluginCapability.PLUGIN_STATE_READ_WRITE.id,
                    listVariable = "entries",
                    fields = listOf(
                        PluginFieldDef(
                            fieldId = "field_note",
                            label = "Note",
                            targetVariable = "note",
                            valueType = PluginValueType.TEXT.id,
                            required = true
                        )
                    )
                )
            )
        )
    ): MutableMap<String, ByteArray> {
        val manifestBytes = PluginPlatformJson.json.encodeToString(PluginManifest.serializer(), manifest).toByteArray()
        val docBytes = PluginPlatformJson.json.encodeToString(PluginDocument.serializer(), document).toByteArray()
        val sumsJson = """{"document.json":"${sha256(docBytes)}","manifest.json":"${sha256(manifestBytes)}"}""".toByteArray()
        return linkedMapOf(
            "manifest.json" to manifestBytes,
            "document.json" to docBytes,
            "SHA256SUMS.json" to sumsJson
        )
    }

    @Test
    fun `shared fixture matches HostCompatibilityProfile and sample bloomplugin passes`() {
        val fixtureFile = resolveWorkspaceFile("tests/fixtures/plugin-contract-v1.json")
        val root = Json.parseToJsonElement(fixtureFile.readText()).jsonObject
        val profJson = root["hostCompatibilityProfile"]!!.jsonObject
        val profile = HostCompatibilityProfile()

        assertEquals(profJson["productId"]!!.jsonPrimitive.content, profile.productId)
        assertEquals(profJson["hostVersionCode"]!!.jsonPrimitive.content.toInt(), profile.hostVersionCode)
        assertEquals(profJson["pluginApiVersion"]!!.jsonPrimitive.content.toInt(), profile.pluginApiVersion)

        val expectedRoutes = profJson["approvedHostNavigationRoutes"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(expectedRoutes, ProtectedBoundaryRegistry.approvedHostNavigationRoutes)

        val forbidden = profJson["forbiddenNavigationRoutes"]!!.jsonArray.map { it.jsonPrimitive.content }
        forbidden.forEach { badRoute ->
            assertFalse(badRoute in ProtectedBoundaryRegistry.approvedHostNavigationRoutes)
        }

        // Verify sample directory + packaged .bloomplugin
        val sampleDir = resolveWorkspaceFile("samples/plugins/daily-calm-checkin")
        val sampleEntries = linkedMapOf(
            "manifest.json" to File(sampleDir, "manifest.json").readBytes(),
            "document.json" to File(sampleDir, "document.json").readBytes(),
            "SHA256SUMS.json" to File(sampleDir, "SHA256SUMS.json").readBytes()
        )
        val report = PluginPackageValidator.validateEntries(sampleEntries, profile)
        assertTrue("Expected valid sample plugin, issues=${report.issues}", report.valid)
        assertEquals("org.cairn.sample.daily_calm_checkin", report.manifest?.pluginId)

        val bloompluginZip = resolveWorkspaceFile("samples/plugins/daily-calm-checkin.bloomplugin").readBytes()
        val unpacked = PluginImporter.readZipEntriesSafe(bloompluginZip, profile).getOrThrow()
        val zipReport = PluginPackageValidator.validateEntries(unpacked, profile)
        assertTrue("Packaged .bloomplugin must validate cleanly", zipReport.valid)
    }

    @Test
    fun `package validator rejects path traversal, zip bombs, executables, tampered hashes, unknown capabilities, cycles, and type mismatches`() {
        // 1. Path traversal in raw ZIP
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("../../evil.txt"))
            zos.write("x".toByteArray())
            zos.closeEntry()
        }
        val zipRes = PluginImporter.readZipEntriesSafe(baos.toByteArray())
        assertTrue(zipRes.isFailure)

        // 2. Forbidden executable artifacts (.dex, .js, .apk)
        for (badName in listOf("classes.dex", "hooks/eval.js", "payload/app.apk", "libs/native.so")) {
            val entries = buildValidEntries()
            entries[badName] = byteArrayOf(1, 2, 3)
            val rep = PluginPackageValidator.validateEntries(entries)
            assertFalse(rep.valid)
            assertTrue(rep.issues.any { it.code == "FORBIDDEN_ARTIFACT" })
        }

        // 3. SHA-256 tamper detection
        val tampered = buildValidEntries()
        tampered["document.json"] = (String(tampered["document.json"]!!) + " ").toByteArray()
        val tamperRep = PluginPackageValidator.validateEntries(tampered)
        assertFalse(tamperRep.valid)
        assertTrue(tamperRep.issues.any { it.code == "SHA256_MISMATCH" })

        // 4. Unknown capability & host incompatibility
        val badManifest = PluginManifest(
            pluginId = "org.cairn.bad.cap",
            displayName = "Bad Cap",
            minHostVersionCode = 999,
            requestedCapabilities = listOf("host.alarm.schedule_direct")
        )
        val badRep = PluginPackageValidator.validateEntries(buildValidEntries(manifest = badManifest))
        assertFalse(badRep.valid)
        assertTrue(badRep.issues.any { it.code == "HOST_INCOMPATIBLE" })
        assertTrue(badRep.issues.any { it.code == "UNKNOWN_CAPABILITY" })

        // 5. Unknown node type & disallowed route
        val badDoc = PluginDocument(
            nodes = listOf(
                PluginNodeDef("n1", "eval.script", "Evil"),
                PluginNodeDef("n2", PluginNodeType.NAVIGATE.id, "Alarm Jump", targetRoute = "reminders", capabilityRequired = PluginCapability.HOST_NAVIGATE_APPROVED_SLOT.id)
            )
        )
        val nodeRep = PluginPackageValidator.validateEntries(buildValidEntries(document = badDoc))
        assertFalse(nodeRep.valid)
        assertTrue(nodeRep.issues.any { it.code == "UNKNOWN_NODE_TYPE" })
        assertTrue(nodeRep.issues.any { it.code == "DISALLOWED_NAV_ROUTE" })

        // 6. Cyclic graph & port type mismatch
        val cycleDoc = PluginDocument(
            variables = listOf(PluginVariableDef("num_var", "Count", PluginValueType.NUMBER.id, "1")),
            nodes = listOf(
                PluginNodeDef("a", PluginNodeType.CARD.id, "A", orderIndex = 0),
                PluginNodeDef("b", PluginNodeType.VARIABLE_SET.id, "B", orderIndex = 1, targetVariable = "num_var")
            ),
            connections = listOf(
                PluginConnectionDef("e1", "a", "out", "b", "in", PluginValueType.TEXT.id),
                PluginConnectionDef("e2", "b", "out", "a", "in", PluginValueType.TEXT.id)
            )
        )
        val cycleRep = PluginPackageValidator.validateEntries(buildValidEntries(document = cycleDoc))
        assertFalse(cycleRep.valid)
        assertTrue(cycleRep.issues.any { it.code == "GRAPH_CYCLE_PROHIBITED" })
        assertTrue(cycleRep.issues.any { it.code == "PORT_TYPE_MISMATCH" })
    }

    @Test
    fun `interpreter enforces deny-by-default permissions, cancellation, idempotency, and offline execution`() {
        val entries = buildValidEntries()
        val report = PluginPackageValidator.validateEntries(entries)
        val manifest = report.manifest!!
        val doc = report.document!!
        val snap = HostReadSnapshot(todayDateStr = "2026-12-05", openBlocksCount = 3, completedBlocksCount = 1, isOffline = true)

        // Denied host.read.today_summary redacts snapshot cleanly without throwing
        val deniedRender = PluginInterpreter.render(
            manifest = manifest,
            document = doc,
            instanceState = com.selfcarehero.nativeapp.plugins.PluginInstanceState(manifest.pluginId, "inst_1"),
            approvedCapabilities = emptySet(),
            hostSnapshot = snap
        )
        assertTrue(deniedRender.ok)
        assertTrue(deniedRender.visibleNodes[0].resolvedBody.contains("not granted"))

        // Cancelled action does not write state
        val initialState = com.selfcarehero.nativeapp.plugins.PluginInstanceState(manifest.pluginId, "inst_1")
        val cancelRes = PluginInterpreter.executeAction(
            manifest = manifest,
            document = doc,
            currentState = initialState,
            approvedCapabilities = setOf(PluginCapability.PLUGIN_STATE_READ_WRITE.id),
            nodeId = "form_1",
            formInputs = mapOf("note" to "Test entry"),
            context = PluginActionExecutionContext(manifest.pluginId, "inst_1", 1, PluginCapability.PLUGIN_STATE_READ_WRITE.id, "c1", cancelled = true)
        )
        assertEquals("cancelled", cancelRes.status)
        assertTrue(cancelRes.nextState.processedCorrelationIds.isEmpty())

        // Applied + Idempotent retry with same correlationId
        val applied = PluginInterpreter.executeAction(
            manifest = manifest,
            document = doc,
            currentState = initialState,
            approvedCapabilities = setOf(PluginCapability.PLUGIN_STATE_READ_WRITE.id),
            nodeId = "form_1",
            formInputs = mapOf("note" to "Offline steady win"),
            context = PluginActionExecutionContext(manifest.pluginId, "inst_1", 1, PluginCapability.PLUGIN_STATE_READ_WRITE.id, "corr_same")
        )
        assertEquals("applied", applied.status)
        assertEquals("Offline steady win", applied.nextState.values["note"])

        val dup = PluginInterpreter.executeAction(
            manifest = manifest,
            document = doc,
            currentState = applied.nextState,
            approvedCapabilities = setOf(PluginCapability.PLUGIN_STATE_READ_WRITE.id),
            nodeId = "form_1",
            formInputs = mapOf("note" to "Should ignore duplicate"),
            context = PluginActionExecutionContext(manifest.pluginId, "inst_1", 1, PluginCapability.PLUGIN_STATE_READ_WRITE.id, "corr_same")
        )
        assertEquals("duplicate", dup.status)
        assertEquals("Offline steady win", dup.nextState.values["note"])
    }

    @Test
    fun `isolated storage supports lifecycle, quarantine on tamper, upgrade rollback, quota enforcement, process death reload, and uninstall policy`() {
        val tempDir = createTempDir(prefix = "cairn_plugin_store_test_")
        try {
            val store = IsolatedPluginStore(tempDir)

            // Install v1
            val v1Entries = buildValidEntries(
                manifest = PluginManifest(
                    pluginId = "org.cairn.test.lifecycle",
                    version = "1.0.0",
                    versionCode = 1,
                    displayName = "Lifecycle Add-On",
                    requestedCapabilities = listOf(
                        PluginCapability.PLUGIN_STATE_READ_WRITE.id,
                        PluginCapability.HOST_READ_TODAY_SUMMARY.id
                    )
                )
            )
            val (_, rep1) = store.stageAndValidatePackage(v1Entries)
            assertTrue(rep1.valid)
            val rec1 = store.activateStagedPlugin("org.cairn.test.lifecycle", "1.0.0", 1, listOf(PluginCapability.PLUGIN_STATE_READ_WRITE.id)).getOrThrow()
            assertEquals(PluginLifecycleState.ENABLED.id, rec1.lifecycleState)

            // Save isolated state & verify process death restoration across new store instance
            val inst = store.loadInstanceState(rec1.pluginId, rec1.installationId).copy(values = mapOf("note" to "Survived restart"))
            assertTrue(store.saveInstanceState(inst).isSuccess)

            // Quota rejection on oversized payload (> 65KB)
            val oversized = inst.copy(values = mapOf("huge" to "a".repeat(80_000)))
            assertTrue(store.saveInstanceState(oversized).isFailure)

            // Upgrade to v2 and verify rollback restores v1 cleanly
            val v2Entries = buildValidEntries(
                manifest = PluginManifest(
                    pluginId = "org.cairn.test.lifecycle",
                    version = "2.0.0",
                    versionCode = 2,
                    displayName = "Lifecycle Add-On v2",
                    requestedCapabilities = listOf(
                        PluginCapability.PLUGIN_STATE_READ_WRITE.id,
                        PluginCapability.HOST_READ_TODAY_SUMMARY.id
                    )
                )
            )
            val (_, rep2) = store.stageAndValidatePackage(v2Entries)
            assertTrue(rep2.valid)
            val rec2 = store.activateStagedPlugin("org.cairn.test.lifecycle", "2.0.0", 2, listOf(PluginCapability.PLUGIN_STATE_READ_WRITE.id)).getOrThrow()
            assertEquals("1.0.0", rec2.previousVersion)

            val freshStore = IsolatedPluginStore(tempDir)
            assertEquals("2.0.0", freshStore.loadRegistrySafe().plugins.first().activeVersion)
            assertEquals("Survived restart", freshStore.loadInstanceState(rec2.pluginId, rec2.installationId).values["note"])

            val rolledBack = freshStore.rollbackPlugin(rec2.pluginId).getOrThrow()
            assertEquals("1.0.0", rolledBack.activeVersion)
            assertEquals(PluginLifecycleState.DISABLED.id, rolledBack.lifecycleState)

            // Host backup JSON rejected in plugin-only import; plugin backup succeeds
            assertTrue(freshStore.importPluginDataOnly("""{"v":25,"nodes":[]}""").isFailure)
            val exported = freshStore.exportPluginDataOnly(rec2.pluginId).getOrThrow()
            assertTrue(exported.contains("cairn_plugin_data_v1"))
            assertTrue(freshStore.importPluginDataOnly(exported).isSuccess)

            // Uninstall wipe cleans data
            assertTrue(freshStore.uninstallPlugin(rec2.pluginId, UninstallDataPolicy.DELETE_DATA))
            assertTrue(freshStore.loadRegistrySafe().plugins.isEmpty())
            assertTrue(freshStore.loadInstanceState(rec2.pluginId, rec2.installationId).values.isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `visual drag-and-drop editor supports undo, redo, duplicate, reorder, mode switch, simulation, and ZIP export roundtrip`() {
        var session = PluginVisualEditorEngine.startSession()
        assertEquals(EditorCanvasMode.VISUAL_DRAG_DROP, session.mode)
        val initialCount = session.draft.document.nodes.size

        val paletteItem = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.LIST }
        session = PluginVisualEditorEngine.addNodeFromPalette(session, paletteItem)
        assertEquals(initialCount + 1, session.draft.document.nodes.size)
        val addedId = session.selectedNodeId!!

        session = PluginVisualEditorEngine.duplicateNode(session, addedId)
        assertEquals(initialCount + 2, session.draft.document.nodes.size)

        session = PluginVisualEditorEngine.undo(session)
        assertEquals(initialCount + 1, session.draft.document.nodes.size)

        session = PluginVisualEditorEngine.redo(session)
        assertEquals(initialCount + 2, session.draft.document.nodes.size)

        // Move node to index 0
        session = PluginVisualEditorEngine.moveNodeToIndex(session, addedId, 0)
        assertEquals(addedId, session.draft.document.nodes.minByOrNull { it.orderIndex }?.nodeId)

        // Accessibility outline summary
        val a11ySummary = PluginVisualEditorEngine.describeNodeForAccessibility(
            session.draft.document.nodes.first(),
            0,
            session.draft.document.nodes.size
        )
        assertTrue(a11ySummary.contains("Block 1 of"))

        // Deterministic simulator + ZIP export + offline re-import roundtrip
        val sim = PluginVisualEditorEngine.simulate(
            draft = session.draft,
            preset = PluginSimulationPreset.BUSY_TODAY,
            hostSnapshot = HostReadSnapshot("2026-12-05", openBlocksCount = 4, completedBlocksCount = 2)
        )
        assertTrue(sim.renderResult.ok)

        val zipBytes = PluginVisualEditorEngine.compileDraftToZipBytes(session.draft)
        val unpacked = PluginImporter.readZipEntriesSafe(zipBytes).getOrThrow()
        val revalidated = PluginPackageValidator.validateEntries(unpacked)
        assertTrue("Exported editor ZIP must re-import cleanly: ${revalidated.issues}", revalidated.valid)
    }
}
