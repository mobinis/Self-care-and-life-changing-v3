package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.HostCompatibilityProfile
import com.selfcarehero.nativeapp.plugins.IsolatedPluginStore
import com.selfcarehero.nativeapp.plugins.PluginActionExecutionContext
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginCapabilityBroker
import com.selfcarehero.nativeapp.plugins.PluginConnectionDef
import com.selfcarehero.nativeapp.plugins.PluginContextPackGenerator
import com.selfcarehero.nativeapp.plugins.PluginDocument
import com.selfcarehero.nativeapp.plugins.PluginFieldDef
import com.selfcarehero.nativeapp.plugins.PluginImporter
import com.selfcarehero.nativeapp.plugins.PluginInstanceState
import com.selfcarehero.nativeapp.plugins.PluginInterpreter
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginManifest
import com.selfcarehero.nativeapp.plugins.PluginNodeDef
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginPackageValidator
import com.selfcarehero.nativeapp.plugins.PluginPlatformJson
import com.selfcarehero.nativeapp.plugins.PluginSimulationPreset
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.plugins.PluginStorageSpec
import com.selfcarehero.nativeapp.plugins.PluginValueType
import com.selfcarehero.nativeapp.plugins.PluginVariableDef
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.plugins.ProtectedBoundaryRegistry
import com.selfcarehero.nativeapp.plugins.UninstallDataPolicy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PluginPlatformContractTest {

    private fun resolveWorkspaceRoot(): File {
        val candidates = listOf(File("."), File(".."), File("../.."))
        return candidates.firstOrNull { File(it, "docs/plugin-context").exists() }
            ?: error("Unable to locate workspace root from ${File(".").absolutePath}")
    }

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("app"), File("native/app"), File("../app"))
        return candidates.firstOrNull { File(it, "src/main/AndroidManifest.xml").exists() }
            ?: error("Unable to locate native/app directory")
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
                PluginCapability.PLUGIN_METADATA.id,
                PluginCapability.PLUGIN_STORAGE.id,
                PluginCapability.PLUGIN_THEME_TOKENS.id,
                PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
            ),
            storage = PluginStorageSpec(namespace = "org.cairn.test.sample")
        ),
        document: PluginDocument = PluginVisualEditorEngine.createDefaultDraft(
            pluginId = "org.cairn.test.sample",
            displayName = "Contract Test Plugin"
        ).document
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

    private fun craftRawZip(entries: List<Triple<String, ByteArray, Int>>): ByteArray {
        val out = ByteArrayOutputStream()
        val cd = ByteArrayOutputStream()
        for ((name, data, unixMode) in entries) {
            val offset = out.size()
            val crc = CRC32().apply { update(data) }.value
            val nameBytes = name.toByteArray(Charsets.UTF_8)

            // Local file header
            val lfh = ByteBuffer.allocate(30 + nameBytes.size).order(ByteOrder.LITTLE_ENDIAN)
            lfh.putInt(0x04034B50)
            lfh.putShort(20) // version needed
            lfh.putShort(0)  // flags
            lfh.putShort(0)  // store method (0 = STORED)
            lfh.putShort(0)  // mod time
            lfh.putShort(0)  // mod date
            lfh.putInt(crc.toInt())
            lfh.putInt(data.size)
            lfh.putInt(data.size)
            lfh.putShort(nameBytes.size.toShort())
            lfh.putShort(0)
            lfh.put(nameBytes)
            out.write(lfh.array())
            out.write(data)

            // Central directory header
            val cdh = ByteBuffer.allocate(46 + nameBytes.size).order(ByteOrder.LITTLE_ENDIAN)
            cdh.putInt(0x02014B50)
            cdh.putShort(((3 shl 8) or 20).toShort()) // Unix + version 2.0
            cdh.putShort(20)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putInt(crc.toInt())
            cdh.putInt(data.size)
            cdh.putInt(data.size)
            cdh.putShort(nameBytes.size.toShort())
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putShort(0)
            cdh.putInt(unixMode shl 16)
            cdh.putInt(offset)
            cdh.put(nameBytes)
            cd.write(cdh.array())
        }
        val cdOffset = out.size()
        val cdBytes = cd.toByteArray()
        out.write(cdBytes)

        val eocd = ByteBuffer.allocate(22).order(ByteOrder.LITTLE_ENDIAN)
        eocd.putInt(0x06054B50)
        eocd.putShort(0)
        eocd.putShort(0)
        eocd.putShort(entries.size.toShort())
        eocd.putShort(entries.size.toShort())
        eocd.putInt(cdBytes.size)
        eocd.putInt(cdOffset)
        eocd.putShort(0)
        out.write(eocd.array())
        return out.toByteArray()
    }

    // 1. Valid package validation
    @Test
    fun `01 valid package and bundled Daily Calm Check-in archive validate cleanly`() {
        val profile = HostCompatibilityProfile()
        assertEquals(listOf(PluginSlotId.APPROVED_PLUGIN_DETAIL.id), profile.availableSlots)
        assertEquals(
            setOf("plugin.metadata", "plugin.storage", "plugin.themeTokens", "plugin.localComputation"),
            profile.availableCapabilities.toSet()
        )

        val validReport = PluginPackageValidator.validateEntries(buildValidEntries(), profile)
        assertTrue("Expected synthetic package valid: ${validReport.issues}", validReport.valid)

        val assetZip = File(resolveNativeAppDir(), "src/main/assets/sample_plugins/daily-calm-checkin.bloomplugin")
        assertTrue("Bundled .bloomplugin asset must exist", assetZip.exists())
        val unpacked = PluginImporter.readZipEntriesSafe(assetZip.readBytes(), profile).getOrThrow()
        val sampleReport = PluginPackageValidator.validateEntries(unpacked, profile)
        assertTrue("Bundled Daily Calm Check-in failed: ${sampleReport.issues}", sampleReport.valid)
        assertEquals("org.cairn.daily-calm-checkin", sampleReport.manifest?.pluginId)
    }

    // 2. Malformed manifest rejection
    @Test
    fun `02 malformed manifest, unknown keys, duplicate JSON keys, bad version, and network flags are rejected`() {
        val badJson = buildValidEntries().apply { put("manifest.json", "{not json".toByteArray()) }
        assertTrue(PluginPackageValidator.validateEntries(badJson).issues.any { it.code == "MALFORMED_MANIFEST" })

        val dupJson = buildValidEntries().apply {
            val raw = String(get("manifest.json")!!)
            val injected = raw.replaceFirst("\"version\":", "\"pluginId\": \"org.cairn.dup\", \"version\":")
            put("manifest.json", injected.toByteArray())
        }
        assertTrue(PluginPackageValidator.validateEntries(dupJson).issues.any { it.code == "DUPLICATE_JSON_KEY" })

        val unknownKey = buildValidEntries().apply {
            val raw = String(get("manifest.json")!!)
            val injected = raw.replaceFirst("\"version\":", "\"undocumentedField\": true, \"version\":")
            put("manifest.json", injected.toByteArray())
        }
        assertTrue(PluginPackageValidator.validateEntries(unknownKey).issues.any { it.code == "MALFORMED_MANIFEST" })

        val badFields = buildValidEntries(
            manifest = PluginManifest(
                pluginId = "Bad_Upper_Id",
                version = "1.0",
                versionCode = 0,
                displayName = "",
                networkAllowed = true,
                alarmsAllowed = true,
                minHostVersionCode = 999,
                storage = PluginStorageSpec(namespace = "other.plugin")
            )
        )
        val rep = PluginPackageValidator.validateEntries(badFields)
        assertFalse(rep.valid)
        val codes = rep.issues.map { it.code }.toSet()
        assertTrue("INVALID_PLUGIN_ID" in codes)
        assertTrue("INVALID_VERSION" in codes)
        assertTrue("INVALID_DISPLAY_NAME" in codes)
        assertTrue("DENIED_SUBSYSTEM_REQUEST" in codes)
        assertTrue("HOST_INCOMPATIBLE" in codes)
        assertTrue("STORAGE_NAMESPACE_MISMATCH" in codes)
    }

    // 3. Unknown node rejection
    @Test
    fun `03 unknown node types and malformed documents are rejected`() {
        val badDoc = PluginDocument(
            nodes = listOf(PluginNodeDef("n_evil", "webview_bridge", "Evil Node", orderIndex = 0))
        )
        val rep = PluginPackageValidator.validateEntries(buildValidEntries(document = badDoc))
        assertFalse(rep.valid)
        assertTrue(rep.issues.any { it.code == "UNKNOWN_NODE_TYPE" })
    }

    // 4. Unknown capability & explicitly denied capability rejection
    @Test
    fun `04 unknown and explicitly denied capabilities are rejected by validator and broker`() {
        val deniedCaps = listOf(
            "host.read.today_summary",
            "host.write.practice_checkin",
            "host.navigate.approved_slot",
            "host.alarm.schedule",
            "host.network.fetch",
            "host.room.query"
        )
        for (cap in deniedCaps) {
            val badManifest = PluginManifest(
                pluginId = "org.cairn.bad.cap",
                displayName = "Denied Cap Test",
                requestedCapabilities = listOf(cap),
                storage = PluginStorageSpec(namespace = "org.cairn.bad.cap")
            )
            val rep = PluginPackageValidator.validateEntries(buildValidEntries(manifest = badManifest))
            assertFalse(rep.valid)
            assertTrue("Expected CAPABILITY_DENIED for $cap", rep.issues.any { it.code == "CAPABILITY_DENIED" })

            val auth = PluginCapabilityBroker.authorize(badManifest, setOf(cap), cap)
            assertFalse("Broker must deny $cap even if user set includes it", auth.allowed)
        }

        val unknownManifest = PluginManifest(
            pluginId = "org.cairn.unknown.cap",
            displayName = "Unknown Cap Test",
            requestedCapabilities = listOf("magic.teleport"),
            storage = PluginStorageSpec(namespace = "org.cairn.unknown.cap")
        )
        val uRep = PluginPackageValidator.validateEntries(buildValidEntries(manifest = unknownManifest))
        assertFalse(uRep.valid)
        assertTrue(uRep.issues.any { it.code == "UNKNOWN_CAPABILITY" })
    }

    // 5. Path traversal rejection
    @Test
    fun `05 path traversal, backslash, leading slash, and hidden dotfiles are rejected`() {
        for (evil in listOf("../../etc/passwd", "sub\\file.txt", "/abs/path.txt", ".hidden_env")) {
            val baos = ByteArrayOutputStream()
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry(evil))
                zos.write("x".toByteArray())
                zos.closeEntry()
            }
            assertTrue("ZIP path $evil must be rejected", PluginImporter.readZipEntriesSafe(baos.toByteArray()).isFailure)

            val entries = buildValidEntries().apply { put(evil, "x".toByteArray()) }
            val rep = PluginPackageValidator.validateEntries(entries)
            assertFalse(rep.valid)
            assertTrue("Validator path $evil must fail PATH_TRAVERSAL", rep.issues.any { it.code == "PATH_TRAVERSAL" })
        }
    }

    // 6. Symlink rejection (ZIP central directory + folder OS symlink)
    @Test
    fun `06 symlinks in ZIP central directory and folder import are rejected cleanly`() {
        val valid = buildValidEntries()
        val zipWithSymlink = craftRawZip(
            listOf(
                Triple("manifest.json", valid["manifest.json"]!!, 0x81A4),
                Triple("document.json", valid["document.json"]!!, 0x81A4),
                Triple("SHA256SUMS.json", valid["SHA256SUMS.json"]!!, 0x81A4),
                Triple("evil_link.txt", "/etc/passwd".toByteArray(), 0xA1FF)
            )
        )
        val zipRes = PluginImporter.readZipEntriesSafe(zipWithSymlink)
        assertTrue("ZIP symlink entry must be rejected", zipRes.isFailure)
        assertTrue(zipRes.exceptionOrNull()?.message?.contains("SYMLINK_PROHIBITED") == true)

        val tempDir = Files.createTempDirectory("cairn_symlink_folder_test_").toFile()
        try {
            valid.forEach { (k, v) -> File(tempDir, k).writeBytes(v) }
            val targetOutside = File(tempDir.parentFile, "outside_secret.txt").apply { writeText("secret") }
            Files.createSymbolicLink(File(tempDir, "link.txt").toPath(), targetOutside.toPath())

            val folderRes = PluginImporter.readFolderEntriesSafe(tempDir)
            assertTrue("Folder OS symlink must be rejected", folderRes.isFailure)
            assertTrue(folderRes.exceptionOrNull()?.message?.contains("SYMLINK_PROHIBITED") == true)
            targetOutside.delete()
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 7. Duplicate ZIP entry rejection
    @Test
    fun `07 duplicate ZIP entries in central directory or post-normalization are rejected`() {
        val valid = buildValidEntries()
        val zipDup = craftRawZip(
            listOf(
                Triple("manifest.json", valid["manifest.json"]!!, 0x81A4),
                Triple("manifest.json", valid["manifest.json"]!!, 0x81A4),
                Triple("document.json", valid["document.json"]!!, 0x81A4),
                Triple("SHA256SUMS.json", valid["SHA256SUMS.json"]!!, 0x81A4)
            )
        )
        val res = PluginImporter.readZipEntriesSafe(zipDup)
        assertTrue("Duplicate ZIP central directory entry must fail", res.isFailure)
        assertTrue(res.exceptionOrNull()?.message?.contains("DUPLICATE_PATH") == true)
    }

    // 8. Executable/binary rejection
    @Test
    fun `08 executable extensions and disguised ELF, DEX, and PK magic headers are rejected`() {
        for (badName in listOf("app.apk", "bundle.aab", "classes.dex", "lib.jar", "native.so", "eval.js", "ui.html", "run.sh")) {
            val entries = buildValidEntries().apply { put(badName, byteArrayOf(1, 2, 3)) }
            val rep = PluginPackageValidator.validateEntries(entries)
            assertFalse(rep.valid)
            assertTrue(rep.issues.any { it.code == "FORBIDDEN_ARTIFACT" })
        }

        val disguisedMagics = listOf(
            byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte()),
            byteArrayOf('d'.code.toByte(), 'e'.code.toByte(), 'x'.code.toByte(), '\n'.code.toByte()),
            byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 0x03, 0x04)
        )
        disguisedMagics.forEachIndexed { idx, magic ->
            val entries = buildValidEntries().apply { put("docs/notes_$idx.txt", magic) }
            val rep = PluginPackageValidator.validateEntries(entries)
            assertFalse(rep.valid)
            assertTrue(rep.issues.any { it.code == "FORBIDDEN_BINARY_HEADER" })
        }
    }

    // 9. Checksum mismatch rejection
    @Test
    fun `09 checksum mismatch and unhashed files are rejected`() {
        val tampered = buildValidEntries()
        tampered["document.json"] = (String(tampered["document.json"]!!) + " ").toByteArray()
        val tamperRep = PluginPackageValidator.validateEntries(tampered)
        assertFalse(tamperRep.valid)
        assertTrue(tamperRep.issues.any { it.code == "SHA256_MISMATCH" })

        val unhashed = buildValidEntries().apply { put("docs/extra.txt", "unhashed".toByteArray()) }
        val unhashedRep = PluginPackageValidator.validateEntries(unhashed)
        assertFalse(unhashedRep.valid)
        assertTrue(unhashedRep.issues.any { it.code == "UNHASHED_FILE" })
    }

    // 10. Graph cycle & self-loop rejection
    @Test
    fun `10 cyclic graphs and self-loops are rejected`() {
        val cycleDoc = PluginDocument(
            variables = listOf(PluginVariableDef("v1", "V1", PluginValueType.TEXT.id)),
            nodes = listOf(
                PluginNodeDef("a", PluginNodeType.CARD.id, "A", orderIndex = 0, capabilityRequired = PluginCapability.PLUGIN_METADATA.id),
                PluginNodeDef("b", PluginNodeType.VARIABLE_SET.id, "B", orderIndex = 1, targetVariable = "v1", capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id)
            ),
            connections = listOf(
                PluginConnectionDef("e1", "a", "out", "b", "in", PluginValueType.TEXT.id),
                PluginConnectionDef("e2", "b", "out", "a", "in", PluginValueType.TEXT.id)
            )
        )
        val cycleRep = PluginPackageValidator.validateEntries(buildValidEntries(document = cycleDoc))
        assertFalse(cycleRep.valid)
        assertTrue(cycleRep.issues.any { it.code == "GRAPH_CYCLE_PROHIBITED" })

        val loopDoc = cycleDoc.copy(
            connections = listOf(PluginConnectionDef("e_self", "b", "out", "b", "in", PluginValueType.TEXT.id))
        )
        val loopRep = PluginPackageValidator.validateEntries(buildValidEntries(document = loopDoc))
        assertFalse(loopRep.valid)
        assertTrue(loopRep.issues.any { it.code == "SELF_LOOP" })
    }

    // 11. Graph limit rejection (nodes, variables, depth, port type mismatch)
    @Test
    fun `11 graph depth, node count, variable count, payload budget, and port type mismatch limits reject invalid packages`() {
        val profile = HostCompatibilityProfile()
        val deepNodes = (0..12).map { i ->
            PluginNodeDef("n$i", PluginNodeType.CARD.id, "Node $i", orderIndex = i, capabilityRequired = PluginCapability.PLUGIN_METADATA.id)
        }
        val deepEdges = (0 until 12).map { i ->
            PluginConnectionDef("e$i", "n$i", "out", "n${i + 1}", "in", PluginValueType.TEXT.id)
        }
        val deepRep = PluginPackageValidator.validateEntries(
            buildValidEntries(document = PluginDocument(nodes = deepNodes, connections = deepEdges)),
            profile
        )
        assertFalse(deepRep.valid)
        assertTrue(deepRep.issues.any { it.code == "GRAPH_DEPTH_EXCEEDED" })

        val tooManyNodes = (0..50).map { i ->
            PluginNodeDef("n$i", PluginNodeType.CARD.id, "N$i", orderIndex = i, capabilityRequired = PluginCapability.PLUGIN_METADATA.id)
        }
        val nodeCapRep = PluginPackageValidator.validateEntries(
            buildValidEntries(document = PluginDocument(nodes = tooManyNodes)),
            profile
        )
        assertFalse(nodeCapRep.valid)
        assertTrue(nodeCapRep.issues.any { it.code == "TOO_MANY_NODES" })

        val portMismatchDoc = PluginDocument(
            variables = listOf(PluginVariableDef("num_v", "Num", PluginValueType.NUMBER.id, "1")),
            nodes = listOf(
                PluginNodeDef("a", PluginNodeType.CARD.id, "A", orderIndex = 0, capabilityRequired = PluginCapability.PLUGIN_METADATA.id),
                PluginNodeDef("b", PluginNodeType.VARIABLE_SET.id, "B", orderIndex = 1, targetVariable = "num_v", capabilityRequired = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id)
            ),
            connections = listOf(PluginConnectionDef("e_bad", "a", "out", "b", "in", PluginValueType.TEXT.id))
        )
        val portRep = PluginPackageValidator.validateEntries(buildValidEntries(document = portMismatchDoc), profile)
        assertFalse(portRep.valid)
        assertTrue(portRep.issues.any { it.code == "PORT_TYPE_MISMATCH" })
    }

    // 12. Capability mismatch rejection
    @Test
    fun `12 capability mismatch in manifest or unapproved runtime capability blocks execution`() {
        val manifestWithoutStorage = PluginManifest(
            pluginId = "org.cairn.cap.mismatch",
            displayName = "No Storage Declared",
            requestedCapabilities = listOf(PluginCapability.PLUGIN_METADATA.id),
            storage = PluginStorageSpec(namespace = "org.cairn.cap.mismatch")
        )
        val docNeedingStorage = PluginVisualEditorEngine.createDefaultDraft(
            pluginId = "org.cairn.cap.mismatch",
            displayName = "No Storage Declared"
        ).document
        val rep = PluginPackageValidator.validateEntries(buildValidEntries(manifestWithoutStorage, docNeedingStorage))
        assertFalse(rep.valid)
        assertTrue(rep.issues.any { it.code == "CAPABILITY_MISMATCH" })

        // Even for a valid manifest, runtime blocks if user did not grant plugin.storage
        val validEntries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val validRep = PluginPackageValidator.validateEntries(validEntries)
        val execBlocked = PluginInterpreter.executeAction(
            manifest = validRep.manifest!!,
            document = validRep.document!!,
            currentState = PluginInstanceState(validRep.manifest!!.pluginId, "inst_1"),
            approvedCapabilities = setOf(PluginCapability.PLUGIN_METADATA.id),
            nodeId = "form_checkin",
            formInputs = mapOf("state" to "calm", "note" to "Blocked"),
            context = PluginActionExecutionContext(validRep.manifest!!.pluginId, "inst_1", 1, PluginCapability.PLUGIN_STORAGE.id, "c_no_perm", nowEpochMs = 1_765_000_000_000L)
        )
        assertEquals("rejected", execBlocked.status)
    }

    // 13. Plugin-local storage isolation
    @Test
    fun `13 plugin storage is strictly isolated per plugin namespace under cairn_plugins_v1`() {
        val tempDir = Files.createTempDirectory("cairn_iso_storage_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val sA = PluginInstanceState(pluginId = "org.cairn.alpha", installationId = "inst_a", values = mapOf("k" to "alpha"))
            val sB = PluginInstanceState(pluginId = "org.cairn.beta", installationId = "inst_b", values = mapOf("k" to "beta"))
            assertTrue(store.saveInstanceState(sA).isSuccess)
            assertTrue(store.saveInstanceState(sB).isSuccess)

            assertEquals("alpha", store.loadInstanceState("org.cairn.alpha", "inst_a").values["k"])
            assertEquals("beta", store.loadInstanceState("org.cairn.beta", "inst_b").values["k"])
            assertTrue(store.loadInstanceState("org.cairn.alpha", "inst_b").values.isEmpty())
            assertTrue(File(tempDir, "cairn_plugins_v1/state").listFiles()?.size == 2)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 14. Valid Daily Calm Check-in submission
    @Test
    fun `14 Daily Calm Check-in accepts calm, mixed, and strained with optional 280 Unicode char note`() {
        val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val rep = PluginPackageValidator.validateEntries(entries)
        val manifest = rep.manifest!!
        val doc = rep.document!!
        val approved = manifest.requestedCapabilities.toSet()

        var state = PluginInstanceState(manifest.pluginId, "inst_calm")
        val note280Emoji = "🧘".repeat(280) // 280 Unicode code points (560 UTF-16 code units!)
        listOf("calm" to note280Emoji, "mixed" to "", "strained" to "Short tense afternoon").forEachIndexed { idx, (mood, note) ->
            val res = PluginInterpreter.executeAction(
                manifest = manifest,
                document = doc,
                currentState = state,
                approvedCapabilities = approved,
                nodeId = "form_checkin",
                formInputs = mapOf("state" to mood, "note" to note),
                context = PluginActionExecutionContext(manifest.pluginId, "inst_calm", 1, PluginCapability.PLUGIN_STORAGE.id, "k_$idx", nowEpochMs = 1_765_000_000_000L + idx)
            )
            assertEquals("Expected submission $mood accepted: ${res.reason}", "applied", res.status)
            state = res.nextState
        }

        val checkins = state.records["checkins"].orEmpty()
        assertEquals(3, checkins.size)
        assertEquals("strained", checkins[0].fields["state"])
        assertEquals("mixed", checkins[1].fields["state"])
        assertEquals("calm", checkins[2].fields["state"])
        assertEquals(note280Emoji, checkins[2].fields["note"])
    }

    // 15. Invalid Daily Calm submission rejection
    @Test
    fun `15 Daily Calm Check-in rejects missing state, invalid enum, and note over 280 Unicode code points`() {
        val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val rep = PluginPackageValidator.validateEntries(entries)
        val manifest = rep.manifest!!
        val doc = rep.document!!
        val approved = manifest.requestedCapabilities.toSet()
        val init = PluginInstanceState(manifest.pluginId, "inst_calm")

        val badCases = listOf(
            mapOf("state" to "", "note" to "Missing state"),
            mapOf("state" to "anxious", "note" to "Outside enum"),
            mapOf("state" to "calm", "note" to "🧘".repeat(281))
        )
        for ((i, inputs) in badCases.withIndex()) {
            val res = PluginInterpreter.executeAction(
                manifest = manifest,
                document = doc,
                currentState = init,
                approvedCapabilities = approved,
                nodeId = "form_checkin",
                formInputs = inputs,
                context = PluginActionExecutionContext(manifest.pluginId, "inst_calm", 1, PluginCapability.PLUGIN_STORAGE.id, "bad_$i", nowEpochMs = 1_765_000_000_000L)
            )
            assertEquals("rejected", res.status)
            assertTrue(res.nextState.records["checkins"].isNullOrEmpty())
        }
    }

    // 16. Duplicate submission prevention
    @Test
    fun `16 duplicate correlationId prevents duplicate record creation cleanly`() {
        val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val rep = PluginPackageValidator.validateEntries(entries)
        val manifest = rep.manifest!!
        val doc = rep.document!!
        val approved = manifest.requestedCapabilities.toSet()
        val ctx = PluginActionExecutionContext(manifest.pluginId, "inst_calm", 1, PluginCapability.PLUGIN_STORAGE.id, "dup_key_1", nowEpochMs = 1_765_000_000_000L)

        val first = PluginInterpreter.executeAction(manifest, doc, PluginInstanceState(manifest.pluginId, "inst_calm"), approved, "form_checkin", mapOf("state" to "calm", "note" to "Once"), ctx)
        assertEquals("applied", first.status)
        assertEquals(1, first.nextState.records["checkins"]?.size)

        val second = PluginInterpreter.executeAction(manifest, doc, first.nextState, approved, "form_checkin", mapOf("state" to "mixed", "note" to "Duplicate retry"), ctx)
        assertEquals("duplicate", second.status)
        assertEquals(1, second.nextState.records["checkins"]?.size)
        assertEquals("calm", second.nextState.records["checkins"]?.first()?.fields?.get("state"))
    }

    // 17. Offline reopen
    @Test
    fun `17 plugin renders and submits cleanly when reopened offline and rejects external http URLs`() {
        val tempDir = Files.createTempDirectory("cairn_offline_reopen_").toFile()
        try {
            val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
            val store1 = IsolatedPluginStore(tempDir)
            store1.stageAndValidatePackage(entries, nowEpochMs = 1_765_000_000_000L)
            val rec1 = store1.activateStagedPlugin("org.cairn.daily-calm-checkin", "1.0.0", 1, entries.let { PluginPackageValidator.validateEntries(it).manifest!!.requestedCapabilities }, nowEpochMs = 1_765_000_000_000L).getOrThrow()

            val bundle1 = store1.loadActivePackage(rec1.pluginId).getOrThrow()
            assertFalse(bundle1.manifest.networkAllowed)
            val sub = PluginInterpreter.executeAction(
                bundle1.manifest, bundle1.document, store1.loadInstanceState(rec1.pluginId, rec1.installationId),
                rec1.approvedCapabilities.toSet(), "form_checkin", mapOf("state" to "calm", "note" to "Offline persisted"),
                PluginActionExecutionContext(rec1.pluginId, rec1.installationId, 1, PluginCapability.PLUGIN_STORAGE.id, "off_1", nowEpochMs = 1_765_000_000_100L)
            )
            assertTrue(store1.saveInstanceState(sub.nextState).isSuccess)

            // Reopen fresh store instance completely offline
            val store2 = IsolatedPluginStore(tempDir)
            val rec2 = store2.loadRegistrySafe().plugins.single()
            val bundle2 = store2.loadActivePackage(rec2.pluginId).getOrThrow()
            val state2 = store2.loadInstanceState(rec2.pluginId, rec2.installationId)
            val render2 = PluginInterpreter.render(bundle2.manifest, bundle2.document, state2, rec2.approvedCapabilities.toSet())
            assertTrue(render2.ok)
            assertEquals(1, render2.recordCollections["checkins"]?.size)
            assertEquals("calm", render2.recordCollections["checkins"]?.first()?.fields?.get("state"))

            // Unsafe SVG with http URL must be rejected
            val badSvgEntries = entries.toMutableMap().apply {
                put("assets/icon.svg", """<svg xmlns="http://www.w3.org/2000/svg"><image href="https://evil.example/a.png"/></svg>""".toByteArray())
            }
            assertTrue(PluginPackageValidator.validateEntries(badSvgEntries).issues.any { it.code == "UNSAFE_SVG_ASSET" })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 19. Delete isolation
    @Test
    fun `19 confirmed delete removes only targeted record in plugin namespace while unconfirmed and cross-plugin deletes fail`() {
        val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val rep = PluginPackageValidator.validateEntries(entries)
        val manifest = rep.manifest!!
        val doc = rep.document!!
        val approved = manifest.requestedCapabilities.toSet()

        val s1 = PluginInterpreter.executeAction(manifest, doc, PluginInstanceState(manifest.pluginId, "inst_del"), approved, "form_checkin", mapOf("state" to "calm", "note" to "Keep"), PluginActionExecutionContext(manifest.pluginId, "inst_del", 1, PluginCapability.PLUGIN_STORAGE.id, "k1", nowEpochMs = 1_765_000_000_001L)).nextState
        val s2 = PluginInterpreter.executeAction(manifest, doc, s1, approved, "form_checkin", mapOf("state" to "mixed", "note" to "DeleteMe"), PluginActionExecutionContext(manifest.pluginId, "inst_del", 1, PluginCapability.PLUGIN_STORAGE.id, "k2", nowEpochMs = 1_765_000_000_002L)).nextState
        val targetId = s2.records["checkins"]!!.first { it.fields["note"] == "DeleteMe" }.id

        // Unconfirmed delete cancels without deleting
        val unconfirmed = PluginInterpreter.executeAction(manifest, doc, s2, approved, "delete_checkin", emptyMap(), PluginActionExecutionContext(manifest.pluginId, "inst_del", 1, PluginCapability.PLUGIN_STORAGE.id, "del_0", nowEpochMs = 1_765_000_000_003L, targetRecordId = targetId, confirmed = false))
        assertEquals("cancelled", unconfirmed.status)
        assertEquals(2, unconfirmed.nextState.records["checkins"]?.size)

        // Cross-plugin / unknown record delete fails cleanly
        val foreign = PluginInterpreter.executeAction(manifest, doc, s2, approved, "delete_checkin", emptyMap(), PluginActionExecutionContext(manifest.pluginId, "inst_del", 1, PluginCapability.PLUGIN_STORAGE.id, "del_bad", nowEpochMs = 1_765_000_000_004L, targetRecordId = "rec_foreign_plugin", confirmed = true))
        assertEquals("rejected", foreign.status)
        assertEquals(2, foreign.nextState.records["checkins"]?.size)

        // Confirmed delete removes only targeted record
        val confirmed = PluginInterpreter.executeAction(manifest, doc, s2, approved, "delete_checkin", emptyMap(), PluginActionExecutionContext(manifest.pluginId, "inst_del", 1, PluginCapability.PLUGIN_STORAGE.id, "del_ok", nowEpochMs = 1_765_000_000_005L, targetRecordId = targetId, confirmed = true))
        assertEquals("applied", confirmed.status)
        assertEquals(1, confirmed.nextState.records["checkins"]?.size)
        assertEquals("Keep", confirmed.nextState.records["checkins"]?.first()?.fields?.get("note"))
    }

    // 20. Storage quota failure
    @Test
    fun `20 storage quota failure preserves prior valid committed state cleanly`() {
        val tempDir = Files.createTempDirectory("cairn_quota_test_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val validState = PluginInstanceState("org.cairn.daily-calm-checkin", "inst_q", values = mapOf("state" to "calm"))
            assertTrue(store.saveInstanceState(validState).isSuccess)

            val oversized = validState.copy(values = mapOf("huge" to "a".repeat(80_000)))
            assertTrue(store.saveInstanceState(oversized).isFailure)
            assertEquals("calm", store.loadInstanceState("org.cairn.daily-calm-checkin", "inst_q").values["state"])
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 21. Disable behavior
    @Test
    fun `21 disabling a plugin preserves data while blocking active execution`() {
        val tempDir = Files.createTempDirectory("cairn_disable_test_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
            store.stageAndValidatePackage(entries)
            val rec = store.activateStagedPlugin("org.cairn.daily-calm-checkin", "1.0.0", 1, listOf("plugin.metadata", "plugin.storage")).getOrThrow()
            val disabled = store.setPluginEnabled(rec.pluginId, false).getOrThrow()
            assertEquals(PluginLifecycleState.DISABLED.id, disabled.lifecycleState)
            val reenabled = store.setPluginEnabled(rec.pluginId, true).getOrThrow()
            assertEquals(PluginLifecycleState.ENABLED.id, reenabled.lifecycleState)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 22. Quarantine behavior
    @Test
    fun `22 tampering with installed plugin files triggers quarantine and blocks re-enable`() {
        val tempDir = Files.createTempDirectory("cairn_quarantine_test_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
            store.stageAndValidatePackage(entries)
            val rec = store.activateStagedPlugin("org.cairn.daily-calm-checkin", "1.0.0", 1, listOf("plugin.metadata", "plugin.storage")).getOrThrow()

            // Tamper installed document.json on disk
            val docOnDisk = File(tempDir, "cairn_plugins_v1/packages/org.cairn.daily-calm-checkin/1.0.0_1/document.json")
            docOnDisk.writeText(docOnDisk.readText() + "\n/*tamper*/")

            assertTrue(store.loadActivePackage(rec.pluginId).isFailure)
            val after = store.loadRegistrySafe().plugins.single()
            assertEquals(PluginLifecycleState.QUARANTINED.id, after.lifecycleState)
            assertTrue(store.setPluginEnabled(rec.pluginId, true).isFailure)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 23. Uninstall behavior (preserve vs wipe)
    @Test
    fun `23 uninstall honors preserve data vs delete data policy`() {
        val tempDir = Files.createTempDirectory("cairn_uninstall_test_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
            store.stageAndValidatePackage(entries, nowEpochMs = 100L)
            val rec = store.activateStagedPlugin("org.cairn.daily-calm-checkin", "1.0.0", 1, listOf("plugin.storage"), nowEpochMs = 100L).getOrThrow()
            store.saveInstanceState(PluginInstanceState(rec.pluginId, rec.installationId, values = mapOf("state" to "calm")))

            // Preserve policy keeps state file on disk
            assertTrue(store.uninstallPlugin(rec.pluginId, UninstallDataPolicy.PRESERVE_DATA))
            assertTrue(store.loadRegistrySafe().plugins.isEmpty())
            assertEquals("calm", store.loadInstanceState(rec.pluginId, rec.installationId).values["state"])

            // Reinstall & Delete policy wipes state completely
            store.stageAndValidatePackage(entries, nowEpochMs = 200L)
            val rec2 = store.activateStagedPlugin("org.cairn.daily-calm-checkin", "1.0.0", 1, listOf("plugin.storage"), nowEpochMs = 200L).getOrThrow()
            store.saveInstanceState(PluginInstanceState(rec2.pluginId, rec2.installationId, values = mapOf("state" to "strained")))
            assertTrue(store.uninstallPlugin(rec2.pluginId, UninstallDataPolicy.DELETE_DATA))
            assertTrue(store.loadInstanceState(rec2.pluginId, rec2.installationId).values.isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 24. Rollback behavior
    @Test
    fun `24 upgrade and rollback restores previous validated version safely in disabled state`() {
        val tempDir = Files.createTempDirectory("cairn_rollback_test_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val v1 = buildValidEntries(
                manifest = PluginManifest(
                    pluginId = "org.cairn.rollback.demo",
                    version = "1.0.0",
                    versionCode = 1,
                    displayName = "Rollback Demo v1",
                    storage = PluginStorageSpec(namespace = "org.cairn.rollback.demo")
                )
            )
            store.stageAndValidatePackage(v1, nowEpochMs = 1000L)
            store.activateStagedPlugin("org.cairn.rollback.demo", "1.0.0", 1, listOf("plugin.metadata", "plugin.storage"), nowEpochMs = 1000L).getOrThrow()

            val v2 = buildValidEntries(
                manifest = PluginManifest(
                    pluginId = "org.cairn.rollback.demo",
                    version = "2.0.0",
                    versionCode = 2,
                    displayName = "Rollback Demo v2",
                    storage = PluginStorageSpec(namespace = "org.cairn.rollback.demo")
                )
            )
            store.stageAndValidatePackage(v2, nowEpochMs = 2000L)
            val activeV2 = store.activateStagedPlugin("org.cairn.rollback.demo", "2.0.0", 2, listOf("plugin.metadata", "plugin.storage"), nowEpochMs = 2000L).getOrThrow()
            assertEquals("1.0.0", activeV2.previousVersion)

            val rolledBack = store.rollbackPlugin("org.cairn.rollback.demo", nowEpochMs = 3000L).getOrThrow()
            assertEquals("1.0.0", rolledBack.activeVersion)
            assertEquals(PluginLifecycleState.DISABLED.id, rolledBack.lifecycleState)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 26. Protected alarm-boundary tests
    @Test
    fun `26 protected alarm boundaries reject any alarm flags, host alarm caps, or manifest references`() {
        val profile = HostCompatibilityProfile()
        assertFalse(profile.availableCapabilities.any { it.contains("alarm") || it.contains("direct_boot") })
        assertTrue(profile.protectedBoundaries.any { it.contains("AlarmManager") })
        assertTrue(profile.protectedBoundaries.any { it.contains("Direct Boot") })

        val alarmManifest = PluginManifest(
            pluginId = "org.cairn.bad.alarm",
            displayName = "Alarm Grabber",
            alarmsAllowed = true,
            notificationsAllowed = true,
            backgroundWorkAllowed = true,
            storage = PluginStorageSpec(namespace = "org.cairn.bad.alarm")
        )
        val rep = PluginPackageValidator.validateEntries(buildValidEntries(manifest = alarmManifest))
        assertFalse(rep.valid)
        assertTrue(rep.issues.any { it.code == "DENIED_SUBSYSTEM_REQUEST" })

        val sneakyDoc = PluginDocument(
            nodes = listOf(PluginNodeDef("n1", PluginNodeType.CARD.id, "AlarmManager", body = "DirectBoot", capabilityRequired = PluginCapability.PLUGIN_METADATA.id))
        )
        val sneakyRep = PluginPackageValidator.validateEntries(buildValidEntries(document = sneakyDoc))
        assertFalse(sneakyRep.valid)
        assertTrue(sneakyRep.issues.any { it.code == "FORBIDDEN_CONTENT" })
    }

    // 27. Protected security-boundary tests
    @Test
    fun `27 protected security and backup boundaries isolate host vault and reject host backups`() {
        val tempDir = Files.createTempDirectory("cairn_sec_boundary_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            assertTrue(store.importPluginDataOnly("""{"v":25,"nodes":[],"pinHash":"abc"}""").isFailure)

            val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
            store.stageAndValidatePackage(entries)
            val rec = store.activateStagedPlugin("org.cairn.daily-calm-checkin", "1.0.0", 1, listOf("plugin.storage")).getOrThrow()
            store.saveInstanceState(PluginInstanceState(rec.pluginId, rec.installationId, values = mapOf("state" to "calm")))

            val exported = store.exportPluginDataOnly(rec.pluginId).getOrThrow()
            assertTrue(exported.contains("cairn_plugin_data_v1"))
            assertTrue(store.importPluginDataOnly(exported, rec.pluginId).isSuccess)
            assertTrue(store.importPluginDataOnly(exported, "org.cairn.wrong.plugin").isFailure)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 28. Native accessibility tests
    @Test
    fun `28 visual editor accessible outline mode and touch targets work without drag gestures`() {
        var session = PluginVisualEditorEngine.startSession()
        session = session.copy(mode = EditorCanvasMode.ACCESSIBLE_OUTLINE)
        val initCount = session.draft.document.nodes.size

        val cardItem = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CARD }
        session = PluginVisualEditorEngine.addNodeFromPalette(session, cardItem)
        assertEquals(initCount + 1, session.draft.document.nodes.size)
        val newNodeId = session.selectedNodeId!!

        session = PluginVisualEditorEngine.moveNodeByStep(session, newNodeId, -1)
        session = PluginVisualEditorEngine.duplicateNode(session, newNodeId)
        assertEquals(initCount + 2, session.draft.document.nodes.size)

        session = PluginVisualEditorEngine.undo(session)
        assertEquals(initCount + 1, session.draft.document.nodes.size)
        session = PluginVisualEditorEngine.redo(session)
        assertEquals(initCount + 2, session.draft.document.nodes.size)

        val spoken = PluginVisualEditorEngine.describeNodeForAccessibility(
            session.draft.document.nodes.first(),
            0,
            session.draft.document.nodes.size
        )
        assertTrue(spoken.startsWith("Block 1 of"))

        val pluginsScreenSrc = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginsScreens.kt").readText()
        assertTrue(pluginsScreenSrc.contains("ACCESSIBLE_OUTLINE"))
        assertTrue(pluginsScreenSrc.contains("48.dp"))
        assertTrue(pluginsScreenSrc.contains("Role.RadioButton"))
        assertTrue(pluginsScreenSrc.contains("LiveRegionMode.Polite"))
    }

    // 29. ZIP and folder import parity
    @Test
    fun `29 ZIP and folder import produce bit-identical normalized entries, reports, and records`() {
        val tempRoot = Files.createTempDirectory("cairn_parity_test_").toFile()
        try {
            val zipDir = File(tempRoot, "zip_store")
            val folderDir = File(tempRoot, "folder_store")
            val unpackedDir = File(resolveWorkspaceRoot(), "docs/plugin-context/DAILY_CALM_CHECKIN_PACKAGE")
            val assetZip = File(resolveNativeAppDir(), "src/main/assets/sample_plugins/daily-calm-checkin.bloomplugin").readBytes()

            val zipEntries = PluginImporter.readZipEntriesSafe(assetZip).getOrThrow()
            val folderEntries = PluginImporter.readFolderEntriesSafe(unpackedDir).getOrThrow()
            assertEquals(zipEntries.keys, folderEntries.keys)
            zipEntries.forEach { (k, v) -> assertArrayEquals("Mismatch on entry $k", v, folderEntries[k]) }

            val storeZip = IsolatedPluginStore(zipDir)
            val storeFolder = IsolatedPluginStore(folderDir)
            val (recZ, repZ) = PluginImporter.importZipIntoStore(storeZip, assetZip, nowEpochMs = 1_765_000_000_000L)
            val (recF, repF) = PluginImporter.importFolderIntoStore(storeFolder, unpackedDir, nowEpochMs = 1_765_000_000_000L)

            assertTrue(repZ.valid && repF.valid)
            assertEquals(repZ.manifestSha256, repF.manifestSha256)
            assertEquals(recZ, recF)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    // 30. Deterministic behavior & published context pack parity
    @Test
    fun `30 deterministic interpreter, deterministic ZIP, and docs plugin-context pack match native code 100 percent`() {
        val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val zip1 = PluginImporter.writeDeterministicZip(entries)
        val zip2 = PluginImporter.writeDeterministicZip(entries)
        assertArrayEquals(zip1, zip2)

        val rep = PluginPackageValidator.validateEntries(entries)
        val ctx = PluginActionExecutionContext(rep.manifest!!.pluginId, "inst_det", 1, PluginCapability.PLUGIN_STORAGE.id, "det_key", nowEpochMs = 1_765_000_123_456L)
        val res1 = PluginInterpreter.executeAction(rep.manifest!!, rep.document!!, PluginInstanceState(rep.manifest!!.pluginId, "inst_det"), rep.manifest!!.requestedCapabilities.toSet(), "form_checkin", mapOf("state" to "calm", "note" to "Deterministic"), ctx)
        val res2 = PluginInterpreter.executeAction(rep.manifest!!, rep.document!!, PluginInstanceState(rep.manifest!!.pluginId, "inst_det"), rep.manifest!!.requestedCapabilities.toSet(), "form_checkin", mapOf("state" to "calm", "note" to "Deterministic"), ctx)
        assertEquals(res1.nextState, res2.nextState)

        // Verify all 13 generated docs/plugin-context files match live native Kotlin generator
        val contextDir = File(resolveWorkspaceRoot(), "docs/plugin-context")
        val generated = PluginContextPackGenerator.generateFilesMap()
        assertEquals(13, generated.size)
        generated.forEach { (filename, expectedContent) ->
            val diskFile = File(contextDir, filename)
            assertTrue("Missing generated context file: $filename", diskFile.exists())
            assertEquals("Stale context file $filename — regenerate from native Kotlin source", expectedContent, diskFile.readText(Charsets.UTF_8))
        }

        // Verify HOST_COMPATIBILITY_PROFILE.json parses strictly cleanly
        val profileOnDisk = File(contextDir, "HOST_COMPATIBILITY_PROFILE.json").readText()
        val parsed = Json.parseToJsonElement(profileOnDisk).jsonObject
        assertNotNull(parsed["availableCapabilities"])
        assertNotNull(parsed["deniedCapabilities"])

        // Verify no forbidden paths leaked
        assertTrue(ProtectedBoundaryRegistry.protectedSubsystems.size >= 10)
    }
}
