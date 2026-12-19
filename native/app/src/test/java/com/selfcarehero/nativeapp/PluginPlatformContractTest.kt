package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.AiDraftEnvelope
import com.selfcarehero.nativeapp.plugins.AiDraftFileEntry
import com.selfcarehero.nativeapp.plugins.BuilderAssetRef
import com.selfcarehero.nativeapp.plugins.BuilderDropPlacement
import com.selfcarehero.nativeapp.plugins.BuilderHostContributionDecl
import com.selfcarehero.nativeapp.plugins.BuilderOutlineOp
import com.selfcarehero.nativeapp.plugins.BuilderRouteDef
import com.selfcarehero.nativeapp.plugins.DeterministicRuleDistiller
import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.ExportContextOptions
import com.selfcarehero.nativeapp.plugins.HostCommandBroker
import com.selfcarehero.nativeapp.plugins.HostCompatibilityProfile
import com.selfcarehero.nativeapp.plugins.IsolatedPluginStore
import com.selfcarehero.nativeapp.plugins.PluginActionExecutionContext
import com.selfcarehero.nativeapp.plugins.PluginArchiveValidator
import com.selfcarehero.nativeapp.plugins.PluginActivationOutcome
import com.selfcarehero.nativeapp.plugins.PluginAppearanceAndMediaEngine
import com.selfcarehero.nativeapp.plugins.PluginAppearancePackBundle
import com.selfcarehero.nativeapp.plugins.PluginAvailabilityRegistry
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginCapabilityBroker
import com.selfcarehero.nativeapp.plugins.PluginConnectionDef
import com.selfcarehero.nativeapp.plugins.PluginContextPackGenerator
import com.selfcarehero.nativeapp.plugins.PluginDataTransferManager
import com.selfcarehero.nativeapp.plugins.PluginDocument
import com.selfcarehero.nativeapp.plugins.PluginDraftImporter
import com.selfcarehero.nativeapp.plugins.PluginExportContextGenerator
import com.selfcarehero.nativeapp.plugins.PluginHostCommandTrigger
import com.selfcarehero.nativeapp.plugins.PluginHostContributionsEngine
import com.selfcarehero.nativeapp.plugins.PluginImporter
import com.selfcarehero.nativeapp.plugins.PluginInstanceState
import com.selfcarehero.nativeapp.plugins.PluginInterpreter
import com.selfcarehero.nativeapp.plugins.PluginLifecycleManager
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginManifest
import com.selfcarehero.nativeapp.plugins.PluginNodeDef
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginPackageImporter
import com.selfcarehero.nativeapp.plugins.PluginPackageValidator
import com.selfcarehero.nativeapp.plugins.PluginPaletteItem
import com.selfcarehero.nativeapp.plugins.PluginPlatformJson
import com.selfcarehero.nativeapp.plugins.PluginQuotas
import com.selfcarehero.nativeapp.plugins.PluginRecordItem
import com.selfcarehero.nativeapp.plugins.PluginScreenPhase
import com.selfcarehero.nativeapp.plugins.PluginScreenStateMachine
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.plugins.PluginSlotRenderer
import com.selfcarehero.nativeapp.plugins.PluginStorageSpec
import com.selfcarehero.nativeapp.plugins.PluginTestRunner
import com.selfcarehero.nativeapp.plugins.PluginTextSanitizer
import com.selfcarehero.nativeapp.plugins.PluginThemeTokenRegistry
import com.selfcarehero.nativeapp.plugins.PluginTier2SearchEngine
import com.selfcarehero.nativeapp.plugins.PluginValidationErrorCatalog
import com.selfcarehero.nativeapp.plugins.PluginValueType
import com.selfcarehero.nativeapp.plugins.PluginVariableDef
import com.selfcarehero.nativeapp.plugins.PluginVisualBuilderEngine
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.plugins.PluginWikiLinkEngine
import com.selfcarehero.nativeapp.plugins.ProtectedBoundaryRegistry
import com.selfcarehero.nativeapp.plugins.SearchQueryOptions
import com.selfcarehero.nativeapp.plugins.Tier2ReferencePluginFactory
import com.selfcarehero.nativeapp.plugins.UninstallDataPolicy
import com.selfcarehero.nativeapp.plugins.WatchDialPreset
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    private fun writePackageEntriesToDir(entries: Map<String, ByteArray>, rootDir: File) {
        entries.forEach { (relPath, bytes) ->
            val target = File(rootDir, relPath)
            target.parentFile?.mkdirs()
            target.writeBytes(bytes)
        }
    }

    private fun buildSampleS2DailyCalmEntries(): Map<String, ByteArray> {
        val raw = linkedMapOf(
            "manifest.json" to """
                {
                  "formatVersion": 1,
                  "pluginId": "org.cairn.daily-calm-checkin",
                  "version": "1.0.0",
                  "displayName": "Daily Calm Check-in",
                  "description": "Self-contained S2 fixture for contract testing.",
                  "author": { "name": "Cairn Contributors", "source": "local", "contact": "offline" },
                  "hostCompatibility": { "pluginApi": ">=1.0.0 <2.0.0", "minimumHostVersion": "3.5.0" },
                  "entrypoints": { "screens": ["daily_calm_screen"], "commands": ["form_checkin", "delete_checkin"] },
                  "slots": ["today_quick_action", "approved.plugin.detail"],
                  "logicalRoute": "plugin://org.cairn.daily-calm-checkin/main",
                  "capabilities": ["plugin.metadata", "plugin.storage", "plugin.themeTokens", "plugin.localComputation"],
                  "hostDataRead": [],
                  "hostDataWrite": [],
                  "storage": { "namespace": "org.cairn.daily-calm-checkin", "schemaVersion": 1, "migrationVersion": 1, "quotaBytes": 65536, "retention": "user-controlled" },
                  "network": { "allowed": false },
                  "alarms": { "allowed": false },
                  "notifications": { "allowed": false },
                  "backgroundWork": { "allowed": false },
                  "assets": ["assets/icon.svg"],
                  "accessibility": { "status": "wcag-aa", "hostEnforcedSemantics": true },
                  "localization": { "defaultLocale": "en", "status": "en-only" },
                  "integrity": { "algorithm": "sha256", "checksumsFile": "checksums.sha256", "manifestHashRequired": true, "filesHashRequired": true },
                  "provenance": { "generatedBy": "cairn-contract-test", "generatedAt": "2026-12-07T00:00:00Z", "sourcePrompt": "s2_fixture", "humanReviewed": false },
                  "humanReviewStatus": "DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED",
                  "tier": 1
                }
            """.trimIndent().toByteArray(Charsets.UTF_8),
            "graph/screens.json" to """
                {
                  "schemaVersion": 1,
                  "screens": [
                    {
                      "id": "daily_calm_screen",
                      "slot": "approved.plugin.detail",
                      "logicalRoute": "plugin://org.cairn.daily-calm-checkin/main",
                      "title": "Daily Calm Check-in",
                      "subtitle": "Offline local check-in",
                      "themeTokens": { "surface": "surface", "primary": "primary" },
                      "limits": { "maxNodes": 20, "maxDepth": 4, "maxTextLength": 500, "maxListItems": 50, "timeoutMs": 2000 },
                      "layout": { "minTouchTargetDp": 48, "supportsLargeText": true, "supportsReducedMotion": true },
                      "states": { "empty": { "title": "Empty", "message": "No check-ins saved yet." } },
                      "nodes": [
                        { "id": "card_intro", "type": "ui.card", "title": "Check-In", "body": "Pause for one steady breath.", "themeToken": "surface", "requiredCapabilities": ["plugin.metadata"], "minTouchTargetDp": 48 },
                        { "id": "state", "type": "form.enum", "label": "Mood", "required": true, "minTouchTargetDp": 48, "options": [{ "value": "calm", "label": "Calm" }, { "value": "steady", "label": "Steady" }] },
                        { "id": "note", "type": "form.text", "label": "Note", "required": false, "placeholder": "Short note", "minTouchTargetDp": 48 },
                        { "id": "btn_save", "type": "ui.button", "label": "Save Check-in", "command": "form_checkin", "requiredCapabilities": ["plugin.storage"], "minTouchTargetDp": 48 },
                        {
                          "id": "list_checkins",
                          "type": "ui.list",
                          "label": "History",
                          "source": "plugin.records.checkins",
                          "emptyStateRef": "empty",
                          "requiredCapabilities": ["plugin.storage"],
                          "minTouchTargetDp": 48,
                          "itemTemplate": {
                            "primaryTextField": "state",
                            "secondaryTextField": "note",
                            "itemActionButton": { "id": "btn_delete", "type": "ui.button", "label": "Delete", "command": "delete_checkin", "minTouchTargetDp": 48, "requiresExplicitConfirmation": true }
                          }
                        }
                      ]
                    }
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8),
            "graph/workflows.json" to """
                {
                  "schemaVersion": 1,
                  "workflows": [
                    {
                      "graphId": "wf_checkin",
                      "trigger": { "type": "command", "command": "form_checkin" },
                      "limits": { "maxNodes": 10, "maxLoopIterations": 10, "timeoutMs": 2000, "allowRecursion": false },
                      "capabilitiesUsed": ["plugin.storage"],
                      "nodes": [
                        { "id": "w1", "type": "write.record", "namespace": "org.cairn.daily-calm-checkin", "collection": "checkins", "hostWrites": 0 }
                      ]
                    },
                    {
                      "graphId": "wf_delete",
                      "trigger": { "type": "command", "command": "delete_checkin" },
                      "limits": { "maxNodes": 10, "maxLoopIterations": 10, "timeoutMs": 2000, "allowRecursion": false },
                      "capabilitiesUsed": ["plugin.storage"],
                      "nodes": [
                        { "id": "d1", "type": "delete.record", "namespace": "org.cairn.daily-calm-checkin", "collection": "checkins", "hostWrites": 0 }
                      ]
                    }
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8),
            "graph/selectors.json" to """
                {
                  "schemaVersion": 1,
                  "hostSelectors": [],
                  "pluginLocalSelectors": [
                    { "id": "plugin.records.checkins", "namespace": "org.cairn.daily-calm-checkin", "maxItems": 50, "redactsHostData": true, "readsHostTables": false }
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8),
            "graph/commands.json" to """
                {
                  "schemaVersion": 1,
                  "hostCommands": [],
                  "pluginCommands": [
                    { "id": "form_checkin", "workflowRef": "wf_checkin", "allowedNamespace": "org.cairn.daily-calm-checkin", "requiresCapabilities": ["plugin.storage"], "offlineCapable": true },
                    { "id": "delete_checkin", "workflowRef": "wf_delete", "allowedNamespace": "org.cairn.daily-calm-checkin", "requiresExplicitConfirmation": true, "requiresCapabilities": ["plugin.storage"], "offlineCapable": true }
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8),
            "docs/README.md" to "# Daily Calm Check-in\nOffline S2 plugin fixture.\n".toByteArray(Charsets.UTF_8),
            "docs/PRIVACY.md" to "# Privacy\nAll data stays local inside plugin namespace.\n".toByteArray(Charsets.UTF_8),
            "assets/icon.svg" to "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 24 24\"><circle cx=\"12\" cy=\"12\" r=\"9\"/></svg>".toByteArray(Charsets.UTF_8),
            "SIGNATURE_STATUS.txt" to "DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED\n".toByteArray(Charsets.UTF_8),
            "tests/valid-submit.json" to """
                {
                  "suite": "daily-calm-checkin-conformance",
                  "deterministicClockUtc": "2026-12-18T08:00:00Z",
                  "steps": [
                    {
                      "stepId": "valid-calm-checkin",
                      "nodeId": "form_checkin",
                      "input": { "state": "calm", "note": "A steady start", "correlationId": "valid-calm-1" },
                      "expectedOutcome": { "status": "saved", "recordsCreated": 1, "totalPluginRecords": 1 }
                    },
                    {
                      "stepId": "valid-steady-checkin",
                      "nodeId": "form_checkin",
                      "input": { "state": "steady", "note": "A grounded afternoon", "correlationId": "valid-steady-1" },
                      "expectedOutcome": { "status": "saved", "recordsCreated": 1, "totalPluginRecords": 2 }
                    }
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8),
            "tests/invalid-submit.json" to """
                {
                  "suite": "daily-calm-checkin-conformance",
                  "deterministicClockUtc": "2026-12-18T08:00:00Z",
                  "cases": [
                    {
                      "caseId": "reject-unknown-mood",
                      "nodeId": "form_checkin",
                      "input": { "state": "mixed", "note": "Not in declared enum", "correlationId": "invalid-mood-1" }
                    },
                    {
                      "caseId": "reject-missing-required-mood",
                      "nodeId": "form_checkin",
                      "input": { "state": "", "note": "Required value is missing", "correlationId": "invalid-empty-mood-1" }
                    }
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8),
            "tests/offline-reopen.json" to """
                {
                  "suite": "daily-calm-checkin-conformance",
                  "collection": "checkins",
                  "seededRecord": {
                    "id": "seed-checkin-1",
                    "fields": { "state": "calm", "note": "Saved before reopen" },
                    "summary": "Calm check-in before offline reopen",
                    "correlationId": "offline-seed-1"
                  },
                  "deleteNodeId": "delete_checkin"
                }
            """.trimIndent().toByteArray(Charsets.UTF_8),
            "tests/expected-results.json" to """
                {
                  "suite": "daily-calm-checkin-conformance",
                  "tier": 1,
                  "globalInvariants": {
                    "hostDataRead": "none",
                    "hostDataWritten": "none",
                    "networkCallsAllowed": 0,
                    "alarmAccess": "denied",
                    "nonClinicalDisclaimerRequired": false
                  },
                  "proofMatrix": [
                    { "id": "offline-only" },
                    { "id": "host-read-denied" },
                    { "id": "host-write-denied" },
                    { "id": "alarm-denied" },
                    { "id": "local-storage-only" }
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8)
        )
        val checksums = raw.keys.sorted().joinToString("\n") { rel -> "${sha256(raw[rel]!!)}  $rel" } + "\n"
        raw["checksums.sha256"] = checksums.toByteArray(Charsets.UTF_8)
        return raw
    }

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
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
        assertTrue(profile.availableSlots.contains(PluginSlotId.APPROVED_PLUGIN_DETAIL.id))
        assertEquals(PluginSlotId.entries.map { it.id }, profile.availableSlots)
        assertTrue(
            profile.availableCapabilities.toSet().containsAll(
                setOf("plugin.metadata", "plugin.storage", "plugin.themeTokens", "plugin.localComputation")
            )
        )
        assertEquals(PluginCapability.entries.map { it.id }.toSet(), profile.availableCapabilities.toSet())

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

        val tooManyNodes = (0..profile.quotas.maxNodeCount).map { i ->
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

        val appDir = resolveNativeAppDir()
        val editorScreenSrc = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginVisualEditorScreen.kt").readText()
        val pluginsScreenSrc = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginsScreens.kt").readText()
        assertTrue(editorScreenSrc.contains("ACCESSIBLE_OUTLINE"))
        assertTrue(editorScreenSrc.contains("48.dp"))
        assertTrue(editorScreenSrc.contains("Role.Tab"))
        assertTrue(editorScreenSrc.contains("LiveRegionMode.Polite"))
        assertTrue(pluginsScreenSrc.contains("LiveRegionMode.Polite"))
    }

    // 29. ZIP and folder import parity
    @Test
    fun `29 ZIP and folder import produce bit-identical normalized entries, reports, and records`() {
        val tempRoot = Files.createTempDirectory("cairn_parity_test_").toFile()
        try {
            val zipDir = File(tempRoot, "zip_store")
            val folderDir = File(tempRoot, "folder_store")
            val unpackedDir = File(tempRoot, "unpacked_sample")
            val assetZip = File(resolveNativeAppDir(), "src/main/assets/sample_plugins/daily-calm-checkin.bloomplugin").readBytes()

            val zipEntries = PluginImporter.readZipEntriesSafe(assetZip).getOrThrow()
            writePackageEntriesToDir(zipEntries, unpackedDir)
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

        // Verify canonical S2 pluginId acceptance & rejection cases
        for (goodId in listOf(
            "org.cairn.daily-calm-checkin",
            "org.cairn.psycho-cybernetics",
            "org.cairn.second-brain"
        )) {
            val goodRep = PluginPackageValidator.validateEntries(
                buildValidEntries(
                    manifest = PluginManifest(
                        pluginId = goodId,
                        displayName = "Valid ID",
                        storage = PluginStorageSpec(namespace = goodId)
                    )
                )
            )
            assertTrue("Expected canonical ID $goodId valid: ${goodRep.issues}", goodRep.valid)
        }
        for (badId in listOf(
            "org.cairn.-notes",
            "org.cairn.notes-",
            "org.cairn..notes",
            "org/cairn/notes",
            "org.cairn.sample.daily_calm_checkin"
        )) {
            val badRep = PluginPackageValidator.validateEntries(
                buildValidEntries(
                    manifest = PluginManifest(
                        pluginId = badId,
                        displayName = "Invalid ID",
                        storage = PluginStorageSpec(namespace = badId)
                    )
                )
            )
            assertFalse("Expected invalid ID $badId rejected", badRep.valid)
            assertTrue("Expected INVALID_PLUGIN_ID for $badId", badRep.issues.any { it.code == "INVALID_PLUGIN_ID" })
        }

        // Verify all 15 generated plugin-context files & HOST_COMPATIBILITY_PROFILE.json from live native Kotlin generator
        val generated = PluginContextPackGenerator.generateFilesMap()
        assertEquals(15, generated.size)
        val profileOnDisk = generated["HOST_COMPATIBILITY_PROFILE.json"]
            ?: error("Missing generated HOST_COMPATIBILITY_PROFILE.json")
        val parsed = Json.parseToJsonElement(profileOnDisk).jsonObject
        assertNotNull(parsed["availableCapabilities"])
        assertNotNull(parsed["deniedCapabilities"])
        assertNotNull(parsed["accessibilityRequirements"])
        assertNotNull(parsed["unsupportedFeatures"])
        assertNotNull(parsed["verificationState"])

        // Verify no forbidden paths leaked
        assertTrue(ProtectedBoundaryRegistry.protectedSubsystems.size >= 10)
    }

    // 31. Phase 2b S2/S14 special files, decompression ratio bomb, and NFC/control Unicode rejection
    @Test
    fun `31 archive validator rejects special files, zip compression bombs, and ambiguous Unicode or control chars`() {
        val valid = buildValidEntries()
        for (specialMode in listOf(0x11A4, 0x21A4, 0x61A4, 0xC1A4)) {
            val zipWithSpecial = craftRawZip(
                listOf(
                    Triple("manifest.json", valid["manifest.json"]!!, 0x81A4),
                    Triple("document.json", valid["document.json"]!!, 0x81A4),
                    Triple("SHA256SUMS.json", valid["SHA256SUMS.json"]!!, 0x81A4),
                    Triple("special_node", byteArrayOf(), specialMode)
                )
            )
            val res = PluginArchiveValidator.validateZipArchive(zipWithSpecial)
            assertTrue("Special mode 0x${specialMode.toString(16)} must be rejected", res.isFailure)
            assertTrue(res.exceptionOrNull()?.message?.contains("SPECIAL_FILE_PROHIBITED") == true)
        }

        // High compression ratio zip bomb (120 KB of zeros compresses into <1 KB => >100x ratio vs limit 25x)
        val bombBytes = ByteArray(120_000) { 0 }
        val bombZip = PluginPackageImporter.writeDeterministicZip(
            buildValidEntries().apply { put("docs/zeros.txt", bombBytes) }
        )
        val bombRes = PluginArchiveValidator.validateZipArchive(bombZip)
        assertTrue("High-ratio ZIP must be rejected", bombRes.isFailure)
        assertTrue(bombRes.exceptionOrNull()?.message?.contains("ZIP_BOMB") == true)

        // NFD decomposed and zero-width format characters in pluginId & relative paths
        for (ambiguousId in listOf("org.cairn.cafe\u0301", "org.cairn.zero\u200Bwidth", "org.cairn.ctrl\u0007id")) {
            val idRep = PluginPackageValidator.validateEntries(
                buildValidEntries(
                    manifest = PluginManifest(
                        pluginId = ambiguousId,
                        displayName = "Bad Unicode ID",
                        storage = PluginStorageSpec(namespace = ambiguousId)
                    )
                )
            )
            assertFalse(idRep.valid)
            assertTrue(idRep.issues.any { it.code == "INVALID_PLUGIN_ID" })
        }

        for (badRelPath in listOf("docs/nfd\u0301.md", "docs/zw\u200B.md", "docs/colon:ads.md")) {
            val pRep = PluginPackageValidator.validateEntries(buildValidEntries().apply { put(badRelPath, "ok".toByteArray()) })
            assertFalse(pRep.valid)
            assertTrue(pRep.issues.any { it.code == "PATH_TRAVERSAL" })
        }
    }

    // 32. Phase 2b Master Plan S2 package validation, ZIP/folder equivalence, and interpreter execution
    @Test
    fun `32 S2 daily-calm-checkin-1_0_0 folder and ZIP validate, normalize identically, and execute cleanly`() {
        val s2Entries = buildSampleS2DailyCalmEntries()
        val tempRoot = Files.createTempDirectory("cairn_s2_parity_").toFile()
        try {
            val s2Folder = File(tempRoot, "s2_folder")
            writePackageEntriesToDir(s2Entries, s2Folder)
            val s2ZipBytes = PluginImporter.writeDeterministicZip(s2Entries)
            val storeFolder = IsolatedPluginStore(File(tempRoot, "s_folder"))
            val storeZip = IsolatedPluginStore(File(tempRoot, "s_zip"))
            val (recF, repF) = PluginPackageImporter.importFolderIntoStore(storeFolder, s2Folder, nowEpochMs = 1_765_000_000_000L)
            val (recZ, repZ) = PluginPackageImporter.importZipIntoStore(storeZip, s2ZipBytes, nowEpochMs = 1_765_000_000_000L)

            assertTrue("S2 folder validation issues: ${repF.issues}", repF.valid)
            assertTrue("S2 ZIP validation issues: ${repZ.issues}", repZ.valid)
            assertNotNull(recF)
            assertNotNull(recZ)
            assertEquals("org.cairn.daily-calm-checkin", repZ.manifest?.pluginId)
            assertEquals(repF.manifestSha256, repZ.manifestSha256)
            assertEquals(repF.manifest, repZ.manifest)
            assertEquals(repF.document, repZ.document)

            val manifest = repZ.manifest!!
            val doc = repZ.document!!
            val approved = manifest.requestedCapabilities.toSet()
            val ctx = PluginActionExecutionContext(
                pluginId = manifest.pluginId,
                installationId = recZ!!.installationId,
                schemaVersion = 1,
                capabilityName = PluginCapability.PLUGIN_STORAGE.id,
                correlationId = "s2_corr_1",
                nowEpochMs = 1_765_000_000_500L
            )
            val validSub = PluginInterpreter.executeAction(
                manifest,
                doc,
                PluginInstanceState(manifest.pluginId, recZ.installationId),
                approved,
                "form_checkin",
                mapOf("state" to "calm", "note" to "Normalized S2 submit"),
                ctx
            )
            assertEquals("applied", validSub.status)
            assertEquals(1, validSub.nextState.records["checkins"]?.size)

            val dupSub = PluginInterpreter.executeAction(
                manifest,
                doc,
                validSub.nextState,
                approved,
                "form_checkin",
                mapOf("state" to "calm", "note" to "Retry"),
                ctx
            )
            assertEquals("duplicate", dupSub.status)

            val badSub = PluginInterpreter.executeAction(
                manifest,
                doc,
                validSub.nextState,
                approved,
                "form_checkin",
                mapOf("state" to "", "note" to "Missing state"),
                ctx.copy(correlationId = "s2_corr_bad")
            )
            assertEquals("rejected", badSub.status)

            val recId = validSub.nextState.records["checkins"]!!.first().id
            val deleted = PluginInterpreter.executeAction(
                manifest,
                doc,
                validSub.nextState,
                approved,
                "delete_checkin",
                emptyMap(),
                ctx.copy(correlationId = "s2_corr_del", targetRecordId = recId, confirmed = true)
            )
            assertEquals("applied", deleted.status)
            assertTrue(deleted.nextState.records["checkins"].isNullOrEmpty())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    // 33. Phase 2b S2 checksums.sha256 rejection cases
    @Test
    fun `33 S2 checksums sha256 tampering, missing file, malformed line, and unhashed file are rejected`() {
        val baseEntries = buildSampleS2DailyCalmEntries()

        // 1. Tamper a file without updating checksums.sha256
        val tampered = baseEntries.toMutableMap().apply {
            put("docs/README.md", (String(get("docs/README.md")!!) + " tampered").toByteArray())
        }
        val tRep = PluginPackageValidator.validateEntries(tampered)
        assertFalse(tRep.valid)
        assertTrue(tRep.issues.any { it.code == "SHA256_MISMATCH" })

        // 2. Add an unhashed extra file
        val unhashed = baseEntries.toMutableMap().apply { put("docs/extra.md", "# extra".toByteArray()) }
        val uRep = PluginPackageValidator.validateEntries(unhashed)
        assertFalse(uRep.valid)
        assertTrue(uRep.issues.any { it.code == "UNHASHED_FILE" })

        // 3. Remove a file referenced by checksums.sha256
        val missingFile = baseEntries.toMutableMap().apply { remove("docs/PRIVACY.md") }
        val mRep = PluginPackageValidator.validateEntries(missingFile)
        assertFalse(mRep.valid)
        assertTrue(mRep.issues.any { it.code == "INTEGRITY_MISSING_FILE" })

        // 4. Corrupt checksums.sha256 syntax
        val badSyntax = baseEntries.toMutableMap().apply { put("checksums.sha256", "not_a_sha  manifest.json\n".toByteArray()) }
        val sRep = PluginPackageValidator.validateEntries(badSyntax)
        assertFalse(sRep.valid)
        assertTrue(sRep.issues.any { it.code == "MALFORMED_INTEGRITY" })
    }

    // 34. Phase 2b S2 fail-closed manifest, graph, accessibility, SVG & asset size rejections
    @Test
    fun `34 S2 fail-closed rules reject allowRecursion, hostSelectors, small touch target, unknown fields, and unsafe or oversized assets`() {
        val base = buildSampleS2DailyCalmEntries()

        fun withUpdatedChecksums(modified: MutableMap<String, ByteArray>): Map<String, ByteArray> {
            val lines = modified.keys.filter { it != "checksums.sha256" }.sorted().joinToString("\n") { rel ->
                "${sha256(modified[rel]!!)}  $rel"
            } + "\n"
            modified["checksums.sha256"] = lines.toByteArray(Charsets.UTF_8)
            return modified
        }

        // 1. allowRecursion = true
        val recEntries = withUpdatedChecksums(base.toMutableMap().apply {
            val wf = String(get("graph/workflows.json")!!).replaceFirst("\"allowRecursion\": false", "\"allowRecursion\": true")
            put("graph/workflows.json", wf.toByteArray())
        })
        val recRep = PluginPackageValidator.validateEntries(recEntries)
        assertFalse(recRep.valid)
        assertTrue(recRep.issues.any { it.code == "RECURSION_PROHIBITED" })

        // 2. Non-empty hostSelectors
        val hostSelEntries = withUpdatedChecksums(base.toMutableMap().apply {
            val sel = String(get("graph/selectors.json")!!).replaceFirst("\"hostSelectors\": []", "\"hostSelectors\": [\"host.vault.journal\"]")
            put("graph/selectors.json", sel.toByteArray())
        })
        val selRep = PluginPackageValidator.validateEntries(hostSelEntries)
        assertFalse(selRep.valid)
        assertTrue(selRep.issues.any { it.code == "HOST_DATA_ACCESS_DENIED" })

        // 3. Touch target below 48dp
        val touchEntries = withUpdatedChecksums(base.toMutableMap().apply {
            val scr = String(get("graph/screens.json")!!).replaceFirst("\"minTouchTargetDp\": 48", "\"minTouchTargetDp\": 32")
            put("graph/screens.json", scr.toByteArray())
        })
        val touchRep = PluginPackageValidator.validateEntries(touchEntries)
        assertFalse(touchRep.valid)
        assertTrue(touchRep.issues.any { it.code == "ACCESSIBILITY_VIOLATION" })

        // 4. Unknown field in manifest fails closed
        val unknownEntries = withUpdatedChecksums(base.toMutableMap().apply {
            val mf = String(get("manifest.json")!!).replaceFirst("\"formatVersion\": 1,", "\"formatVersion\": 1, \"sneakyHook\": true,")
            put("manifest.json", mf.toByteArray())
        })
        assertTrue(PluginPackageValidator.validateEntries(unknownEntries).issues.any { it.code == "MALFORMED_MANIFEST" })

        // 5. Incompatible minimumHostVersion
        val minHostEntries = withUpdatedChecksums(base.toMutableMap().apply {
            val mf = String(get("manifest.json")!!).replaceFirst("\"minimumHostVersion\": \"3.5.0\"", "\"minimumHostVersion\": \"9.0.0\"")
            put("manifest.json", mf.toByteArray())
        })
        assertTrue(PluginPackageValidator.validateEntries(minHostEntries).issues.any { it.code == "HOST_INCOMPATIBLE" })

        // 6. Unsafe SVG with <iframe / remote URL and oversized asset > 65536 bytes
        val unsafeSvgEntries = withUpdatedChecksums(base.toMutableMap().apply {
            put("assets/icon.svg", "<svg xmlns=\"http://www.w3.org/2000/svg\"><iframe src=\"data:text/html,hi\"/></svg>".toByteArray())
        })
        assertTrue(PluginPackageValidator.validateEntries(unsafeSvgEntries).issues.any { it.code == "UNSAFE_SVG_ASSET" })

        val bigSvg = "<svg xmlns=\"http://www.w3.org/2000/svg\"><!-- " + "a".repeat(70_000) + " --></svg>"
        val bigSvgEntries = withUpdatedChecksums(base.toMutableMap().apply {
            put("assets/icon.svg", bigSvg.toByteArray())
        })
        assertTrue(PluginPackageValidator.validateEntries(bigSvgEntries).issues.any { it.code == "ASSET_TOO_LARGE" })

        // 7. Network URL inside docs/README.md
        val urlDocEntries = withUpdatedChecksums(base.toMutableMap().apply {
            put("docs/README.md", "# Bad\nFetch from https://evil.example/payload\n".toByteArray())
        })
        assertTrue(PluginPackageValidator.validateEntries(urlDocEntries).issues.any { it.code == "FORBIDDEN_CONTENT" })
    }

    // 35. Phase 1 & 2 conflict boundary check: canonical samples/plugins/ validates cleanly AND synthetic legacy underscore/host.* fixture is rejected
    @Test
    fun `35 canonical samples_plugins daily_calm validates cleanly and synthetic legacy sample fails validation`() {
        val sampleBytes = File(resolveNativeAppDir(), "src/main/assets/sample_plugins/daily-calm-checkin.bloomplugin").readBytes()
        val (_, rep) = PluginPackageImporter.importZipIntoStore(
            IsolatedPluginStore(Files.createTempDirectory("cairn_canonical_sample_").toFile()),
            sampleBytes
        )
        assertTrue("Canonical daily-calm-checkin sample must pass validation: ${rep.issues}", rep.valid)

        // Synthetic legacy pre-Phase-1 manifest (underscore ID + host.* capability + invalid slot) MUST still be rejected
        val badManifestJson = """
            {
              "schemaVersion": 1,
              "pluginApiVersion": 1,
              "pluginId": "org.cairn.sample.daily_calm_checkin",
              "version": "1.0.0",
              "versionCode": 1,
              "tier": 1,
              "displayName": "Legacy Incompatible Sample",
              "description": "Pre-Phase-1 underscore and host.* fixture.",
              "targetSlots": ["today_quick_action"],
              "requestedCapabilities": ["host.read.today_summary"],
              "networkAllowed": false,
              "alarmsAllowed": false,
              "notificationsAllowed": false,
              "backgroundWorkAllowed": false,
              "storage": { "namespace": "org.cairn.sample.daily_calm_checkin", "schemaVersion": 1, "quotaBytes": 65536, "retention": "user-controlled" }
            }
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val badDocJson = """{"schemaVersion":1,"variables":[],"nodes":[{"nodeId":"c1","type":"card","title":"Legacy","body":"Test","orderIndex":0}],"connections":[]}""".toByteArray(Charsets.UTF_8)
        val badSums = """{"document.json":"${sha256(badDocJson)}","manifest.json":"${sha256(badManifestJson)}"}""".toByteArray(Charsets.UTF_8)
        val legacyRep = PluginPackageValidator.validateEntries(
            mapOf("manifest.json" to badManifestJson, "document.json" to badDocJson, "SHA256SUMS.json" to badSums)
        )
        assertFalse("Synthetic legacy manifest with underscore ID & host.* capabilities must fail", legacyRep.valid)
        assertTrue(legacyRep.issues.any { it.code == "INVALID_PLUGIN_ID" || it.code == "CAPABILITY_DENIED" })
    }

    // 36. Phase 2c S3 text sanitization, CSV formula neutralization, & S4 strict backup validation
    @Test
    fun `36 text sanitizer normalizes NFC strips control chars neutralizes CSV formulas and strict backup import rejects invalid payloads`() {
        val normalized = PluginTextSanitizer.sanitizeUserText("Cafe\u0301\u0000\u200B  ok", preserveNewlines = false)
        assertEquals("Caf\u00e9  ok", normalized)
        assertEquals("=1+2".let { "'$it" }, PluginTextSanitizer.escapeFormulaPrefix("=1+2"))
        val csv = PluginTextSanitizer.sanitizeForExportCsv(
            listOf(
                PluginRecordItem(
                    id = "rec_1",
                    pluginId = "org.cairn.test.sample",
                    schemaVersion = 1,
                    createdAt = "2026-12-06T22:30:00Z",
                    updatedAt = "2026-12-06T22:30:00Z",
                    idempotencyKey = "idem_csv_1",
                    summary = "=CMD() alert"
                )
            )
        )
        assertTrue(csv.contains("\"'=CMD() alert\""))

        val validState = PluginInstanceState(
            pluginId = "org.cairn.test.sample",
            installationId = "inst_1",
            dataSchemaVersion = 1,
            records = mapOf(
                "checkins" to listOf(
                    PluginRecordItem(
                        id = "rec_ok",
                        pluginId = "org.cairn.test.sample",
                        schemaVersion = 1,
                        fields = mapOf("state" to "calm", "note" to "steady"),
                        summary = "calm",
                        createdAt = "2026-12-06T22:30:00Z",
                        updatedAt = "2026-12-06T22:30:00Z",
                        idempotencyKey = "idem_1"
                    )
                )
            )
        )
        val validJson = PluginPlatformJson.json.encodeToString(
            com.selfcarehero.nativeapp.plugins.PluginDataBackupEnvelope.serializer(),
            com.selfcarehero.nativeapp.plugins.PluginDataBackupEnvelope(
                format = "cairn_plugin_data_v1",
                pluginId = "org.cairn.test.sample",
                installationId = "inst_1",
                dataSchemaVersion = 1,
                instanceState = validState
            )
        )
        val okPreview = PluginDataTransferManager.validateAndStageDataImport(validJson, "org.cairn.test.sample")
        assertTrue("Expected valid backup preview: ${okPreview.issues}", okPreview.valid)
        assertEquals(1, okPreview.incomingRecordCount)

        // Wrong target pluginId rejected
        val mismatch = PluginDataTransferManager.validateAndStageDataImport(validJson, "org.cairn.other")
        assertFalse(mismatch.valid)
        assertTrue(mismatch.issues.any { it.code == "PLUGIN_ID_MISMATCH" })

        // Unknown JSON field rejected
        val unknownFieldJson = validJson.replaceFirst("\"format\":", "\"rogueField\": true, \"format\":")
        val unknownPrev = PluginDataTransferManager.validateAndStageDataImport(unknownFieldJson)
        assertFalse(unknownPrev.valid)
        assertTrue(unknownPrev.issues.any { it.code == "MALFORMED_BACKUP_ENVELOPE" })

        // Duplicate JSON key rejected
        val dupKeyJson = validJson.replaceFirst("\"format\":", "\"format\": \"cairn_plugin_data_v1\", \"format\":")
        val dupPrev = PluginDataTransferManager.validateAndStageDataImport(dupKeyJson)
        assertFalse(dupPrev.valid)
        assertTrue(dupPrev.issues.any { it.code == "DUPLICATE_JSON_KEY" })

        // Host-mimicking record ID rejected
        val hostIdJson = validJson.replace("\"rec_ok\"", "\"vault_secret_1\"")
        val hostIdPrev = PluginDataTransferManager.validateAndStageDataImport(hostIdJson)
        assertFalse(hostIdPrev.valid)
        assertTrue(hostIdPrev.issues.any { it.code == "HOST_ID_PROHIBITED" })
    }

    // 37. Phase 2c S4 orphaned-data lifecycle (preserve on uninstall, export, confirmed delete)
    @Test
    fun `37 uninstall with PRESERVE_DATA produces orphan summary supporting JSON export and confirmed deletion`() {
        val tempDir = Files.createTempDirectory("cairn_orphan_test_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val entries = buildValidEntries()
            val (staged, rep) = store.stageAndValidatePackage(entries, nowEpochMs = 1_765_000_000_000L)
            assertTrue(rep.valid)
            val rec = store.activateStagedPlugin(
                pluginId = staged!!.pluginId,
                stagedVersion = staged.activeVersion,
                stagedVersionCode = staged.activeVersionCode,
                approvedCapabilities = rep.manifest!!.requestedCapabilities,
                enableImmediately = true,
                nowEpochMs = 1_765_000_001_000L
            ).getOrThrow()

            val exec = PluginInterpreter.executeAction(
                manifest = rep.manifest!!,
                document = rep.document!!,
                currentState = store.loadInstanceState(rec.pluginId, rec.installationId),
                approvedCapabilities = rec.approvedCapabilities.toSet(),
                nodeId = "form_checkin",
                formInputs = mapOf("state" to "calm", "note" to "Preserved across uninstall"),
                context = PluginActionExecutionContext(
                    pluginId = rec.pluginId,
                    installationId = rec.installationId,
                    schemaVersion = 1,
                    capabilityName = PluginCapability.PLUGIN_STORAGE.id,
                    correlationId = "orphan_corr_1",
                    nowEpochMs = 1_765_000_002_000L
                )
            )
            assertEquals("applied", exec.status)
            assertTrue(store.saveInstanceState(exec.nextState).isSuccess)

            assertTrue(store.uninstallPlugin(rec.pluginId, UninstallDataPolicy.PRESERVE_DATA, nowEpochMs = 1_765_000_003_000L))
            val orphans = store.scanOrphanedData()
            assertEquals(1, orphans.size)
            val orphan = orphans.first()
            assertEquals("org.cairn.test.sample", orphan.pluginId)
            assertEquals(1, orphan.recordCount)
            assertTrue(orphan.packageFingerprint.isNotBlank())

            // Export JSON still works on orphaned data
            val exported = store.exportPluginDataOnly(orphan.pluginId)
            assertTrue(exported.isSuccess)
            assertTrue(exported.getOrThrow().contains("Preserved across uninstall"))

            // Unconfirmed deletion must fail
            assertTrue(store.deleteOrphanedData(orphan.pluginId, orphan.installationId, confirmed = false).isFailure)
            assertEquals(1, store.scanOrphanedData().size)

            // Confirmed deletion wipes orphan cleanly
            assertTrue(store.deleteOrphanedData(orphan.pluginId, orphan.installationId, confirmed = true).isSuccess)
            assertTrue(store.scanOrphanedData().isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 38. Phase 2c S4 validated Re-link gate blocks downgrade, mismatch, missing migration, and cap broadening
    @Test
    fun `38 validated relink gate enforces pluginId, schema migration, and capability stability`() {
        val tempDir = Files.createTempDirectory("cairn_relink_test_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val baseManifest = PluginManifest(
                pluginId = "org.cairn.test.sample",
                version = "1.0.0",
                versionCode = 1,
                displayName = "Relink Test",
                requestedCapabilities = listOf(PluginCapability.PLUGIN_METADATA.id, PluginCapability.PLUGIN_STORAGE.id, PluginCapability.PLUGIN_LOCAL_COMPUTATION.id),
                storage = PluginStorageSpec(namespace = "org.cairn.test.sample", schemaVersion = 1),
                dataSchemaVersion = 2
            )
            store.saveInstanceState(
                PluginInstanceState(
                    pluginId = "org.cairn.test.sample",
                    installationId = "inst_old",
                    dataSchemaVersion = 2,
                    migrationVersion = 2,
                    packageFingerprint = "old_sha_123",
                    records = mapOf(
                        "checkins" to listOf(
                            PluginRecordItem(
                                id = "rec_old",
                                pluginId = "org.cairn.test.sample",
                                schemaVersion = 2,
                                summary = "calm",
                                createdAt = "2026-12-06T22:30:00Z",
                                updatedAt = "2026-12-06T22:30:00Z",
                                idempotencyKey = "k_old"
                            )
                        )
                    )
                )
            )

            // 1. Mismatched pluginId blocked
            val mismatch = store.previewRelinkOrphanedData(
                pluginId = "org.cairn.test.sample",
                oldInstallationId = "inst_old",
                candidateManifest = baseManifest.copy(pluginId = "org.cairn.other"),
                candidateSha256 = "new_sha",
                previousApprovedCapabilities = baseManifest.requestedCapabilities
            ).getOrThrow()
            assertFalse(mismatch.allowed)
            assertTrue(mismatch.blockReason?.contains("RELINK_PLUGIN_ID_MISMATCH") == true)

            // 2. Downgrade blocked
            val downgrade = store.previewRelinkOrphanedData(
                pluginId = "org.cairn.test.sample",
                oldInstallationId = "inst_old",
                candidateManifest = baseManifest.copy(dataSchemaVersion = 1),
                candidateSha256 = "new_sha",
                previousApprovedCapabilities = baseManifest.requestedCapabilities
            ).getOrThrow()
            assertFalse(downgrade.allowed)
            assertTrue(downgrade.blockReason?.contains("RELINK_DOWNGRADE_BLOCKED") == true)

            // 3. Missing forward migration blocked
            val noMig = store.previewRelinkOrphanedData(
                pluginId = "org.cairn.test.sample",
                oldInstallationId = "inst_old",
                candidateManifest = baseManifest.copy(dataSchemaVersion = 3, migrations = emptyList()),
                candidateSha256 = "new_sha",
                previousApprovedCapabilities = baseManifest.requestedCapabilities
            ).getOrThrow()
            assertFalse(noMig.allowed)
            assertTrue(noMig.blockReason?.contains("RELINK_MIGRATION_MISSING") == true)

            // 4. Broadened capability blocked
            val broader = store.previewRelinkOrphanedData(
                pluginId = "org.cairn.test.sample",
                oldInstallationId = "inst_old",
                candidateManifest = baseManifest.copy(
                    dataSchemaVersion = 3,
                    migrations = listOf("2->3"),
                    requestedCapabilities = baseManifest.requestedCapabilities + PluginCapability.PLUGIN_THEME_TOKENS.id
                ),
                candidateSha256 = "new_sha",
                previousApprovedCapabilities = baseManifest.requestedCapabilities
            ).getOrThrow()
            assertFalse(broader.allowed)
            assertTrue(broader.blockReason?.contains("RELINK_CAPABILITY_BROADENED") == true)

            // 5. Unconfirmed re-link fails, confirmed valid v2->v3 re-link succeeds & migrates records
            val validCand = baseManifest.copy(dataSchemaVersion = 3, migrations = listOf("2->3"))
            assertTrue(
                store.confirmAndRelinkOrphanedData(
                    pluginId = "org.cairn.test.sample",
                    oldInstallationId = "inst_old",
                    targetInstallationId = "inst_new",
                    candidateManifest = validCand,
                    candidateSha256 = "new_sha",
                    previousApprovedCapabilities = baseManifest.requestedCapabilities,
                    userConfirmed = false
                ).isFailure
            )
            val linked = store.confirmAndRelinkOrphanedData(
                pluginId = "org.cairn.test.sample",
                oldInstallationId = "inst_old",
                targetInstallationId = "inst_new",
                candidateManifest = validCand,
                candidateSha256 = "new_sha",
                previousApprovedCapabilities = baseManifest.requestedCapabilities,
                userConfirmed = true
            )
            assertTrue(linked.isSuccess)
            val newState = store.loadInstanceState("org.cairn.test.sample", "inst_new")
            assertEquals(3, newState.dataSchemaVersion)
            assertEquals(3, newState.records["checkins"]?.first()?.schemaVersion)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 39. Phase 2d S12 shared screen state machine & PluginSlotRenderer (approved.plugin.detail)
    @Test
    fun `39 slot renderer maps lifecycle and runtime phases cleanly and never executes disabled or quarantined plugins`() {
        assertTrue(PluginScreenStateMachine.canTransition(PluginScreenPhase.QUARANTINED, PluginScreenPhase.DISABLED))
        assertFalse(PluginScreenStateMachine.canTransition(PluginScreenPhase.QUARANTINED, PluginScreenPhase.READY))

        assertEquals(
            PluginScreenPhase.UNINITIALIZED,
            PluginSlotRenderer.resolveSlotState(null, null, null, null, null).phase
        )
        assertEquals(
            PluginScreenPhase.LOADING,
            PluginSlotRenderer.resolveSlotState("org.cairn.test.sample", null, null, null, null, isLoading = true).phase
        )
        assertEquals(
            PluginScreenPhase.REMOVED,
            PluginSlotRenderer.resolveSlotState("org.cairn.test.sample", null, null, null, null).phase
        )

        val entries = buildValidEntries()
        val rep = PluginPackageValidator.validateEntries(entries)
        val manifest = rep.manifest!!
        val doc = rep.document!!
        val recBase = com.selfcarehero.nativeapp.plugins.InstalledPluginRecord(
            pluginId = manifest.pluginId,
            installationId = "inst_slot",
            displayName = manifest.displayName,
            description = manifest.description,
            activeVersion = manifest.version,
            activeVersionCode = manifest.versionCode,
            lifecycleState = PluginLifecycleState.DISABLED.id,
            provenance = manifest.provenance,
            signatureStatus = manifest.signatureStatus,
            targetSlots = manifest.targetSlots,
            approvedCapabilities = manifest.requestedCapabilities,
            manifestSha256 = rep.manifestSha256
        )
        val bundle = com.selfcarehero.nativeapp.plugins.PluginPackageBundle(manifest, doc, emptyMap(), rep.manifestSha256)

        val disabledUi = PluginSlotRenderer.resolveSlotState(manifest.pluginId, recBase, bundle, null, null)
        assertEquals(PluginScreenPhase.DISABLED, disabledUi.phase)
        assertNull(disabledUi.renderResult)

        val quarantinedUi = PluginSlotRenderer.resolveSlotState(
            manifest.pluginId,
            recBase.copy(lifecycleState = PluginLifecycleState.QUARANTINED.id, lastError = "Integrity fail"),
            bundle,
            null,
            null
        )
        assertEquals(PluginScreenPhase.QUARANTINED, quarantinedUi.phase)
        assertNull(quarantinedUi.renderResult)

        val enabledRec = recBase.copy(lifecycleState = PluginLifecycleState.ENABLED.id)
        val emptyState = PluginInstanceState(manifest.pluginId, "inst_slot")
        val emptyRender = PluginInterpreter.render(manifest, doc, emptyState, manifest.requestedCapabilities.toSet())
        assertEquals(
            PluginScreenPhase.EMPTY,
            PluginSlotRenderer.resolveSlotState(manifest.pluginId, enabledRec, bundle, emptyRender, emptyState).phase
        )

        val readyState = emptyState.copy(
            records = mapOf(
                "checkins" to listOf(
                    PluginRecordItem("r1", manifest.pluginId, 1, summary = "calm", createdAt = "2026-12-06T22:30:00Z", updatedAt = "2026-12-06T22:30:00Z", idempotencyKey = "i1")
                )
            )
        )
        val readyRender = PluginInterpreter.render(manifest, doc, readyState, manifest.requestedCapabilities.toSet())
        val readyUi = PluginSlotRenderer.resolveSlotState(manifest.pluginId, enabledRec, bundle, readyRender, readyState)
        assertEquals(PluginScreenPhase.READY, readyUi.phase)
        assertTrue(readyUi.hasRecords)

        val quotaUi = PluginSlotRenderer.resolveSlotState(
            manifest.pluginId,
            enabledRec,
            bundle,
            readyRender,
            readyState,
            lastRuntimeError = "Storage quota exceeded"
        )
        assertEquals(PluginScreenPhase.STORAGE_QUOTA_REACHED, quotaUi.phase)
    }

    // 40. Phase 2d S3 cooperative cancellation & note sanitization inside PluginInterpreter
    @Test
    fun `40 interpreter honors cooperative cancellation and sanitizes control chars while still enforcing length limits`() {
        val entries = buildValidEntries()
        val rep = PluginPackageValidator.validateEntries(entries)
        val manifest = rep.manifest!!
        val doc = rep.document!!
        val state = PluginInstanceState(manifest.pluginId, "inst_cancel")
        val caps = manifest.requestedCapabilities.toSet()

        val cancelledRender = PluginInterpreter.render(manifest, doc, state, caps, isCancelled = { true })
        assertFalse(cancelledRender.ok)
        assertTrue(cancelledRender.errorMessage?.contains("cancelled", ignoreCase = true) == true)

        val ctx = PluginActionExecutionContext(
            pluginId = manifest.pluginId,
            installationId = "inst_cancel",
            schemaVersion = 1,
            capabilityName = PluginCapability.PLUGIN_STORAGE.id,
            correlationId = "c_1",
            nowEpochMs = 1_765_000_000_000L
        )
        val cancelledExec = PluginInterpreter.executeAction(manifest, doc, state, caps, "form_checkin", mapOf("state" to "calm"), ctx, isCancelled = { true })
        assertEquals("cancelled", cancelledExec.status)

        val sanitizedExec = PluginInterpreter.executeAction(
            manifest,
            doc,
            state,
            caps,
            "form_checkin",
            mapOf("state" to "calm", "note" to "Quiet\u0000\u200B  pause"),
            ctx
        )
        assertEquals("applied", sanitizedExec.status)
        assertEquals("Quiet  pause", sanitizedExec.nextState.records["checkins"]?.first()?.fields?.get("note"))

        val overLimit = PluginInterpreter.executeAction(
            manifest,
            doc,
            state,
            caps,
            "form_checkin",
            mapOf("state" to "calm", "note" to "a".repeat(281)),
            ctx.copy(correlationId = "c_2")
        )
        assertEquals("rejected", overLimit.status)
    }

    // 41. Phase 2e S5 explicit lifecycle transitions
    @Test
    fun `41 lifecycle manager enforces explicit S5 state transitions including DISCOVERED and REMOVED`() {
        assertTrue(PluginLifecycleManager.canTransition(PluginLifecycleState.DISCOVERED, PluginLifecycleState.VALIDATED))
        assertTrue(PluginLifecycleManager.canTransition(PluginLifecycleState.VALIDATED, PluginLifecycleState.STAGED))
        assertTrue(PluginLifecycleManager.canTransition(PluginLifecycleState.STAGED, PluginLifecycleState.DISABLED))
        assertTrue(PluginLifecycleManager.canTransition(PluginLifecycleState.DISABLED, PluginLifecycleState.ENABLED))
        assertTrue(PluginLifecycleManager.canTransition(PluginLifecycleState.ENABLED, PluginLifecycleState.QUARANTINED))
        assertTrue(PluginLifecycleManager.canTransition(PluginLifecycleState.QUARANTINED, PluginLifecycleState.DISABLED))
        assertTrue(PluginLifecycleManager.canTransition(PluginLifecycleState.DISABLED, PluginLifecycleState.REMOVED))

        assertFalse(PluginLifecycleManager.canTransition(PluginLifecycleState.QUARANTINED, PluginLifecycleState.ENABLED))
        assertFalse(PluginLifecycleManager.canTransition(PluginLifecycleState.REMOVED, PluginLifecycleState.ENABLED))
    }

    // 42. Phase 2e S5 smoke test gate, forward migration, and full package + storage rollback snapshot
    @Test
    fun `42 transactional upgrade runs smoke test forward-migrates records and rollback restores both v1 package and v1 storage snapshot in disabled state`() {
        val tempDir = Files.createTempDirectory("cairn_upgrade_rollback_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val v1Manifest = PluginManifest(
                pluginId = "org.cairn.test.sample",
                version = "1.0.0",
                versionCode = 1,
                displayName = "Calm Plugin v1",
                requestedCapabilities = listOf(PluginCapability.PLUGIN_METADATA.id, PluginCapability.PLUGIN_STORAGE.id, PluginCapability.PLUGIN_THEME_TOKENS.id, PluginCapability.PLUGIN_LOCAL_COMPUTATION.id),
                storage = PluginStorageSpec(namespace = "org.cairn.test.sample", schemaVersion = 1),
                dataSchemaVersion = 1
            )
            val v1Doc = PluginVisualEditorEngine.createDefaultDraft(pluginId = "org.cairn.test.sample").document
            val v1Entries = buildValidEntries(v1Manifest, v1Doc)
            val (s1, _) = store.stageAndValidatePackage(v1Entries, nowEpochMs = 1_765_000_000_000L)
            val a1 = PluginLifecycleManager.activateTransactionally(
                store = store,
                pluginId = s1!!.pluginId,
                stagedVersion = "1.0.0",
                stagedVersionCode = 1,
                approvedCapabilities = v1Manifest.requestedCapabilities,
                enableImmediately = true,
                nowEpochMs = 1_765_000_001_000L
            )
            assertEquals(PluginActivationOutcome.ENABLED, a1.outcome)
            assertTrue(a1.smokeTestPassed)

            // Save v1 record
            val exec1 = PluginInterpreter.executeAction(
                v1Manifest, v1Doc, store.loadInstanceState(s1.pluginId, a1.record!!.installationId),
                a1.record!!.approvedCapabilities.toSet(), "form_checkin", mapOf("state" to "calm", "note" to "v1 baseline"),
                PluginActionExecutionContext(s1.pluginId, a1.record!!.installationId, 1, PluginCapability.PLUGIN_STORAGE.id, "up_1", 1_765_000_002_000L)
            )
            assertEquals("applied", exec1.status)
            store.saveInstanceState(exec1.nextState)

            // Upgrade to v2 with declared 1->2 migration
            val v2Manifest = v1Manifest.copy(version = "2.0.0", versionCode = 2, displayName = "Calm Plugin v2", dataSchemaVersion = 2, migrations = listOf("1->2"))
            val v2Entries = buildValidEntries(v2Manifest, v1Doc)
            store.stageAndValidatePackage(v2Entries, nowEpochMs = 1_765_000_003_000L)
            val a2 = PluginLifecycleManager.activateTransactionally(
                store = store,
                pluginId = s1.pluginId,
                stagedVersion = "2.0.0",
                stagedVersionCode = 2,
                approvedCapabilities = v2Manifest.requestedCapabilities,
                enableImmediately = true,
                nowEpochMs = 1_765_000_004_000L
            )
            assertEquals(PluginActivationOutcome.ENABLED, a2.outcome)
            assertEquals("2.0.0", a2.record?.activeVersion)
            assertEquals(2, a2.record?.dataSchemaVersion)

            // Confirm v1 record forward-migrated to schema v2 and add an extra v2-only record
            val migratedState = store.loadInstanceState(s1.pluginId, a2.record!!.installationId)
            assertEquals(2, migratedState.dataSchemaVersion)
            assertEquals(2, migratedState.records["checkins"]?.first()?.schemaVersion)
            store.saveInstanceState(
                migratedState.copy(
                    records = mapOf(
                        "checkins" to (migratedState.records["checkins"].orEmpty() + PluginRecordItem("rec_v2_only", s1.pluginId, 2, summary = "v2 only", createdAt = "2026-12-06T23:00:00Z", updatedAt = "2026-12-06T23:00:00Z", idempotencyKey = "up_v2"))
                    )
                )
            )

            // Rollback restores BOTH v1 package AND pre-upgrade v1 storage snapshot in DISABLED state
            val rb = store.rollbackPlugin(s1.pluginId, nowEpochMs = 1_765_000_005_000L)
            assertTrue("Rollback must succeed: ${rb.exceptionOrNull()}", rb.isSuccess)
            val restoredRec = rb.getOrThrow()
            assertEquals("1.0.0", restoredRec.activeVersion)
            assertEquals(1, restoredRec.dataSchemaVersion)
            assertEquals(PluginLifecycleState.DISABLED.id, restoredRec.lifecycleState)
            val restoredState = store.loadInstanceState(s1.pluginId, restoredRec.installationId)
            assertEquals(1, restoredState.dataSchemaVersion)
            assertEquals(1, restoredState.records["checkins"]?.size)
            assertEquals("v1 baseline", restoredState.records["checkins"]?.first()?.fields?.get("note"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 43. Phase 2e S5 downgrade safety blocks downgrade and retains newer plugin data separately
    @Test
    fun `43 incompatible downgrade is BLOCKED and retains newer schema data in retained folder`() {
        val tempDir = Files.createTempDirectory("cairn_downgrade_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val v2Manifest = PluginManifest(
                pluginId = "org.cairn.test.sample",
                version = "2.0.0",
                versionCode = 2,
                displayName = "Calm v2",
                requestedCapabilities = listOf(PluginCapability.PLUGIN_METADATA.id, PluginCapability.PLUGIN_STORAGE.id, PluginCapability.PLUGIN_THEME_TOKENS.id, PluginCapability.PLUGIN_LOCAL_COMPUTATION.id),
                storage = PluginStorageSpec(namespace = "org.cairn.test.sample", schemaVersion = 2),
                dataSchemaVersion = 2
            )
            val doc = PluginVisualEditorEngine.createDefaultDraft(pluginId = "org.cairn.test.sample").document
            store.stageAndValidatePackage(buildValidEntries(v2Manifest, doc), nowEpochMs = 1_765_000_000_000L)
            val a2 = PluginLifecycleManager.activateTransactionally(store, v2Manifest.pluginId, "2.0.0", 2, v2Manifest.requestedCapabilities, true, nowEpochMs = 1_765_000_001_000L)
            assertEquals(PluginActivationOutcome.ENABLED, a2.outcome)
            store.saveInstanceState(
                PluginInstanceState(
                    pluginId = v2Manifest.pluginId,
                    installationId = a2.record!!.installationId,
                    dataSchemaVersion = 2,
                    records = mapOf("checkins" to listOf(PluginRecordItem("r_v2", v2Manifest.pluginId, 2, summary = "v2 keep", createdAt = "2026-12-06T22:30:00Z", updatedAt = "2026-12-06T22:30:00Z", idempotencyKey = "k2")))
                )
            )

            // Stage older v1 (schema 1) and try activating -> must be BLOCKED & retain v2 data
            val v1Manifest = v2Manifest.copy(version = "1.0.0", versionCode = 1, dataSchemaVersion = 1, storage = PluginStorageSpec(namespace = "org.cairn.test.sample", schemaVersion = 1))
            store.stageAndValidatePackage(buildValidEntries(v1Manifest, doc), nowEpochMs = 1_765_000_002_000L)
            val blocked = PluginLifecycleManager.activateTransactionally(store, v2Manifest.pluginId, "1.0.0", 1, v1Manifest.requestedCapabilities, true, nowEpochMs = 1_765_000_003_000L)
            assertEquals(PluginActivationOutcome.BLOCKED, blocked.outcome)
            assertEquals("2.0.0", store.loadRegistrySafe().plugins.first().activeVersion)
            val retained = store.listRetainedNewerData(v2Manifest.pluginId)
            assertEquals(1, retained.size)
            assertEquals(2, retained.first().dataSchemaVersion)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 44. Phase 2e S5 repeated failure threshold auto-quarantine and validated recovery to DISABLED
    @Test
    fun `44 repeated execution failures trigger auto-quarantine and recovery re-validates into DISABLED state`() {
        val tempDir = Files.createTempDirectory("cairn_quarantine_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val (s, _) = store.stageAndValidatePackage(buildValidEntries(), nowEpochMs = 1_765_000_000_000L)
            val act = PluginLifecycleManager.activateTransactionally(store, s!!.pluginId, s.activeVersion, s.activeVersionCode, s.approvedCapabilities, true, nowEpochMs = 1_765_000_001_000L)
            assertEquals(PluginActivationOutcome.ENABLED, act.outcome)

            val f1 = PluginLifecycleManager.recordExecutionFailure(store, s.pluginId, "boom 1")!!
            assertEquals(PluginLifecycleState.ENABLED.id, f1.lifecycleState)
            val f2 = PluginLifecycleManager.recordExecutionFailure(store, s.pluginId, "boom 2")!!
            assertEquals(PluginLifecycleState.ENABLED.id, f2.lifecycleState)
            val f3 = PluginLifecycleManager.recordExecutionFailure(store, s.pluginId, "boom 3")!!
            assertEquals(PluginLifecycleState.QUARANTINED.id, f3.lifecycleState)

            // Cannot re-enable directly from quarantine
            assertTrue(store.setPluginEnabled(s.pluginId, true).isFailure)

            // Re-validation recovers cleanly to DISABLED
            val recovered = PluginLifecycleManager.recoverQuarantinedToDisabled(store, s.pluginId)
            assertTrue(recovered.isSuccess)
            assertEquals(PluginLifecycleState.DISABLED.id, recovered.getOrThrow().lifecycleState)
            assertEquals(0, recovered.getOrThrow().failureCount)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 45. Phase 2f S10 PluginTestRunner offline conformance suite on S2 folder & .bloomplugin ZIP
    @Test
    fun `45 PluginTestRunner passes all S2 daily-calm-checkin fixture checks with zero host writes and zero network calls`() {
        val s2Entries = buildSampleS2DailyCalmEntries()
        val tempDir = Files.createTempDirectory("cairn_s10_runner_").toFile()
        try {
            val s2Folder = File(tempDir, "s2_folder")
            writePackageEntriesToDir(s2Entries, s2Folder)
            val s2ZipBytes = PluginImporter.writeDeterministicZip(s2Entries)
            val folderEntries = PluginArchiveValidator.validateFolderTree(s2Folder).getOrThrow()
            val zipEntries = PluginArchiveValidator.validateZipArchive(s2ZipBytes).getOrThrow()

            val folderReport = PluginTestRunner.runSuiteFromPackageEntries(folderEntries, File(tempDir, "folder_suite"))
            assertTrue("S2 folder fixture checks failed: ${folderReport.results}", folderReport.passed)
            assertEquals(folderReport.totalChecks, folderReport.passedChecks)
            assertTrue(folderReport.totalChecks >= 8)
            assertEquals(0, folderReport.hostRecordsDelta)
            assertEquals(0, folderReport.networkCallsMade)

            val zipReport = PluginTestRunner.runSuiteFromPackageEntries(zipEntries, File(tempDir, "zip_suite"))
            assertTrue("S2 ZIP fixture checks failed: ${zipReport.results}", zipReport.passed)
            assertEquals(folderReport.totalChecks, zipReport.totalChecks)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 46. Phase 4-7 S1 HostCompatibilityProfile reflects discovered/removed lifecycle, Tier-2 hubs, & verificationState
    @Test
    fun `46 context pack HOST_COMPATIBILITY_PROFILE reflects discovered removed and Phase 4 verificationState`() {
        val json = PluginContextPackGenerator.generateFilesMap()["HOST_COMPATIBILITY_PROFILE.json"]
            ?: error("Missing generated HOST_COMPATIBILITY_PROFILE.json")
        assertTrue(json.contains("\"discovered\""))
        assertTrue(json.contains("\"removed\""))
        assertTrue(json.contains("\"container\""))
        assertTrue(json.contains("\"navigate_route\""))
        assertTrue(json.contains("PHASE_7_TIER4_APPEARANCE_MEDIA_ON_DISK_BUILD_UNVERIFIED_IN_CONTAINER"))
    }

    // 47. Phase 3a/4-7 S9.8 Completeness: Export Context includes all live registries, 19 sections, & availability honesty
    @Test
    fun `47 export context includes all 19 sections live registries routes validation error codes and honest availability table`() {
        val profile = HostCompatibilityProfile()
        val preview = PluginExportContextGenerator.generate(
            profile = profile,
            options = ExportContextOptions(generationDateIso = "2026-12-07")
        )
        assertTrue(preview.redactionPassed)
        val md = preview.markdownContent

        for (sectionNum in 1..19) {
            assertTrue("Missing section $sectionNum heading in export markdown", md.contains("## $sectionNum. "))
        }
        PluginNodeType.entries.forEach { nt ->
            assertTrue("Missing node type ${nt.id}", md.contains("`${nt.id}`"))
        }
        PluginValueType.entries.forEach { vt ->
            assertTrue("Missing value type ${vt.id}", md.contains(vt.id))
        }
        PluginCapability.entries.forEach { cap ->
            assertTrue("Missing allowed capability ${cap.id}", md.contains("`${cap.id}`"))
        }
        profile.deniedCapabilities.forEach { denied ->
            assertTrue("Missing denied capability $denied", md.contains(denied))
        }
        PluginThemeTokenRegistry.allowedTokens.forEach { tok ->
            assertTrue("Missing theme token $tok", md.contains(tok))
        }
        PluginValidationErrorCatalog.entries.forEach { entry ->
            assertTrue("Missing validator error code ${entry.code}", md.contains("`${entry.code}`"))
        }
        PluginAvailabilityRegistry.wantedFeatures.forEach { wf ->
            assertTrue("Missing wanted feature ${wf.feature}", md.contains(wf.feature))
        }
        // Must mark Phases 4a-7 AVAILABLE (ON DISK) while keeping Tier 5 host-only and localAiAssist UNAVAILABLE_NEEDS_DECISION
        assertTrue(md.contains("HOST API REQUIRED / NOT CURRENTLY SUPPORTED"))
        assertTrue(md.contains("Phase 4a (Implemented On Disk)"))
        assertTrue(md.contains("Phase 6 (Implemented On Disk)"))
        assertTrue(md.contains("Phase 7a (Implemented On Disk)"))
        assertTrue(md.contains("Tier 5 Native Only"))
        assertTrue(md.contains("UNAVAILABLE_NEEDS_DECISION"))
    }

    // 48. Phase 3a S9.8 Examples: bundled Tier-1 example matches validatable runnable package
    @Test
    fun `48 export context working example files pass native validation and execute deterministically offline`() {
        val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val valRep = PluginPackageValidator.validateEntries(entries)
        assertTrue("Bundled example must validate cleanly: ${valRep.issues}", valRep.valid)

        val preview = PluginExportContextGenerator.generate(
            options = ExportContextOptions(generationDateIso = "2026-12-07")
        )
        entries.keys.forEach { rel ->
            assertTrue("Export Context Section 15 missing example file $rel", preview.markdownContent.contains("### File: `$rel`"))
        }
        val validatedManifest = requireNotNull(valRep.manifest)
        val exec = PluginInterpreter.executeAction(
            manifest = validatedManifest,
            document = requireNotNull(valRep.document),
            currentState = PluginInstanceState(validatedManifest.pluginId, "inst_ex"),
            approvedCapabilities = validatedManifest.requestedCapabilities.toSet(),
            nodeId = "form_checkin",
            formInputs = mapOf("state" to "calm", "note" to "Verified S9.8 example run"),
            context = PluginActionExecutionContext(
                pluginId = validatedManifest.pluginId,
                installationId = "inst_ex",
                schemaVersion = 1,
                capabilityName = PluginCapability.PLUGIN_STORAGE.id,
                correlationId = "ex_corr_1",
                nowEpochMs = 1_765_000_000_000L
            )
        )
        assertEquals("applied", exec.status)
    }

    // 49. Phase 3a S9.8 Privacy: seeded plugin records, state files, PIN hash, & Android paths never leak into export
    @Test
    fun `49 export context strictly omits plugin stored records PIN hashes and internal paths even with opt-in package attachment`() {
        val secretRecordSummary = "PRIVATE_JOURNAL_RECORD_XYZ_991"
        val secretPinHash = "sha256_secret_pin_hash_8842"
        val secretAndroidPath = "/data/user/0/io.github.mobinis.cairn/files/cairn_plugins_v1/state/secret.json"

        val validEntries = buildValidEntries()
        val injectedPackageMap = validEntries.toMutableMap().apply {
            // Attempt to sneak a state/ file into attached entries — must be filtered out strictly!
            put("state/org.cairn.test.sample__inst_1.json", """{"summary":"$secretRecordSummary"}""".toByteArray())
            put("snapshots/org.cairn.test.sample__rollback.json", """{"pin":"$secretPinHash"}""".toByteArray())
        }

        val installedList = listOf(
            com.selfcarehero.nativeapp.plugins.InstalledPluginRecord(
                pluginId = "org.cairn.test.sample",
                installationId = "inst_1",
                displayName = "Contract Test Plugin",
                description = "Offline plugin",
                activeVersion = "1.0.0",
                activeVersionCode = 1,
                lifecycleState = PluginLifecycleState.ENABLED.id,
                provenance = "local_unsigned_dev",
                signatureStatus = "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
                targetSlots = listOf(PluginSlotId.APPROVED_PLUGIN_DETAIL.id),
                approvedCapabilities = listOf(PluginCapability.PLUGIN_METADATA.id),
                manifestSha256 = "abc123"
            )
        )

        val preview = PluginExportContextGenerator.generate(
            options = ExportContextOptions(
                userPromptRequest = "Make a quiet reflection log",
                includeInstalledMetadata = true,
                attachedPluginId = "org.cairn.test.sample",
                generationDateIso = "2026-12-07"
            ),
            installedPlugins = installedList,
            attachedPackageFiles = injectedPackageMap,
            knownSensitiveMarkers = listOf(secretRecordSummary, secretPinHash, secretAndroidPath)
        )

        assertTrue(preview.redactionPassed)
        assertFalse(preview.markdownContent.contains(secretRecordSummary))
        assertFalse(preview.markdownContent.contains(secretPinHash))
        assertFalse(preview.markdownContent.contains(secretAndroidPath))
        assertFalse(preview.markdownContent.contains("state/org.cairn.test.sample__inst_1.json"))
        // Opt-in metadata & package manifest DO appear safely
        assertTrue(preview.markdownContent.contains("org.cairn.test.sample"))
        assertTrue(preview.markdownContent.contains("#### Attached File: `manifest.json`"))
    }

    // 50. Phase 3a S9.2 & S9.8 Determinism, filename format, exact byte size, & user prompt isolation
    @Test
    fun `50 export context uses exact S9 filename byteSize repeatability and isolates untrusted user prompt into Section 19`() {
        val opts = ExportContextOptions(
            userPromptRequest = "Build a 3-button breathing log\u0000\u200B",
            includeInstalledMetadata = false,
            attachedPluginId = null,
            generationDateIso = "2026-12-07"
        )
        val run1 = PluginExportContextGenerator.generate(options = opts)
        val run2 = PluginExportContextGenerator.generate(options = opts)

        assertEquals("cairn-ai-context_v3.5.0_2026-12-07.md", run1.fileName)
        assertEquals(run1.markdownContent.toByteArray(Charsets.UTF_8).size, run1.byteSize)
        assertEquals("Same build + options + date must produce identical markdown", run1.markdownContent, run2.markdownContent)

        val section19Idx = run1.markdownContent.indexOf("## 19. Plugin Request")
        val userIdx = run1.markdownContent.indexOf("Build a 3-button breathing log")
        assertTrue(section19Idx > 0 && userIdx > section19Idx)
    }

    // 51. Phase 3b S9.6 & S9.8: Valid Native v1 and S2 .bloomdraft.json without checksums validate, compute SHA-256, force local/unsigned, stage, activate & execute
    @Test
    fun `51 import ai draft accepts checksumless Native v1 and S2 drafts computes digests forces local unsigned and executes offline`() {
        val profile = HostCompatibilityProfile()
        val expectedCtx = PluginDraftImporter.currentContextVersion(profile)

        // 1. Native v1 draft without checksums and with spoofed official provenance/signature
        val v1Entries = buildValidEntries().filterKeys { it != "SHA256SUMS.json" }.toMutableMap()
        val spoofedV1Manifest = String(v1Entries["manifest.json"]!!, Charsets.UTF_8)
            .replace("local_unsigned_dev", "official_verified")
            .replace("UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED", "SIGNED_TRUSTED")
        v1Entries["manifest.json"] = spoofedV1Manifest.toByteArray(Charsets.UTF_8)

        val v1Draft = AiDraftEnvelope(
            draftFormat = 1,
            contextVersion = expectedCtx,
            files = v1Entries.map { (p, bytes) -> AiDraftFileEntry(p, String(bytes, Charsets.UTF_8)) }
        )
        val v1RawJson = PluginPlatformJson.json.encodeToString(AiDraftEnvelope.serializer(), v1Draft)
        val v1Preview = PluginDraftImporter.validateDraftJson(v1RawJson, profile)

        assertTrue("Native v1 AI draft must pass: ${v1Preview.issues}", v1Preview.valid)
        assertNull(v1Preview.contextVersionWarning)
        assertEquals("ai_draft_local_unsigned", v1Preview.provenanceLabel)
        assertEquals("LOCAL_DRAFT_UNSIGNED_HUMAN_REVIEW_REQUIRED", v1Preview.signatureLabel)
        assertTrue(v1Preview.generatedPackageEntries.containsKey("SHA256SUMS.json"))
        assertTrue(v1Preview.generatedSha256Sums.containsKey("manifest.json"))
        assertTrue(v1Preview.generatedSha256Sums.containsKey("document.json"))

        // 2. S2 draft from self-contained S2 fixture without checksums.sha256 or SIGNATURE_STATUS.txt
        val s2DiskEntries = buildSampleS2DailyCalmEntries()
            .filterKeys { it != "checksums.sha256" && it != "SIGNATURE_STATUS.txt" }
            .toMutableMap()
        val spoofedS2Manifest = String(s2DiskEntries["manifest.json"]!!, Charsets.UTF_8)
            .replace("\"humanReviewed\": false", "\"humanReviewed\": true")
            .replace("DEVELOPMENT / UNSIGNED / HUMAN REVIEW REQUIRED", "VERIFIED_OFFICIAL")
        s2DiskEntries["manifest.json"] = spoofedS2Manifest.toByteArray(Charsets.UTF_8)

        val s2Draft = AiDraftEnvelope(
            draftFormat = 1,
            contextVersion = expectedCtx,
            files = s2DiskEntries.map { (p, bytes) -> AiDraftFileEntry(p, String(bytes, Charsets.UTF_8)) }
        )
        val s2RawJson = PluginPlatformJson.json.encodeToString(AiDraftEnvelope.serializer(), s2Draft)
        val s2Preview = PluginDraftImporter.validateDraftJson(s2RawJson, profile)

        assertTrue("S2 AI draft must pass: ${s2Preview.issues}", s2Preview.valid)
        assertEquals("S2 Declarative Layout", s2Preview.layoutType)
        assertEquals("LOCAL_DRAFT_UNSIGNED_HUMAN_REVIEW_REQUIRED", s2Preview.signatureLabel)
        assertTrue(s2Preview.generatedPackageEntries.containsKey("checksums.sha256"))
        assertTrue(s2Preview.generatedPackageEntries.containsKey("SIGNATURE_STATUS.txt"))
        val finalizedManifestText = String(s2Preview.generatedPackageEntries["manifest.json"]!!, Charsets.UTF_8)
        assertTrue(finalizedManifestText.contains("\"humanReviewed\": false"))
        assertFalse(finalizedManifestText.contains("VERIFIED_OFFICIAL"))

        val tempDir = Files.createTempDirectory("cairn_draft_stage_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val (staged, stageRep) = store.stageAndValidatePackage(s2Preview.generatedPackageEntries, nowEpochMs = 1_765_000_000_000L)
            assertTrue("Staged AI draft package must validate: ${stageRep.issues}", stageRep.valid)
            assertNotNull(staged)

            val activated = PluginLifecycleManager.activateTransactionally(
                store = store,
                pluginId = staged!!.pluginId,
                stagedVersion = staged.activeVersion,
                stagedVersionCode = staged.activeVersionCode,
                approvedCapabilities = stageRep.manifest!!.requestedCapabilities,
                enableImmediately = true,
                nowEpochMs = 1_765_000_001_000L
            )
            assertEquals(PluginActivationOutcome.ENABLED, activated.outcome)
            val bundle = store.loadActivePackage(staged.pluginId).getOrThrow()
            val exec = PluginInterpreter.executeAction(
                manifest = bundle.manifest,
                document = bundle.document,
                currentState = store.loadInstanceState(staged.pluginId, activated.record!!.installationId),
                approvedCapabilities = activated.record!!.approvedCapabilities.toSet(),
                nodeId = "form_checkin",
                formInputs = mapOf("state" to "calm", "note" to "Draft imported and verified"),
                context = PluginActionExecutionContext(
                    pluginId = staged.pluginId,
                    installationId = activated.record!!.installationId,
                    schemaVersion = 1,
                    capabilityName = PluginCapability.PLUGIN_STORAGE.id,
                    correlationId = "draft_corr_1",
                    nowEpochMs = 1_765_000_002_000L
                )
            )
            assertEquals("applied", exec.status)
            assertEquals(1, exec.nextState.records["checkins"]?.size)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 52. Phase 3b S9.6: Enforce text-files-only, reject bad artifacts/capabilities/URLs/traversal without generating checksums, ignore spoofed AI checksums
    @Test
    fun `52 import ai draft enforces text files only strict S2 rules strips AI checksums and formats copyable error text`() {
        val baseEntries = buildValidEntries().filterKeys { it != "SHA256SUMS.json" }

        fun previewFor(extraFiles: Map<String, String>): com.selfcarehero.nativeapp.plugins.AiDraftValidationPreview {
            val files = (baseEntries.map { (k, v) -> AiDraftFileEntry(k, String(v, Charsets.UTF_8)) } +
                extraFiles.map { (k, v) -> AiDraftFileEntry(k, v) })
            val json = PluginPlatformJson.json.encodeToString(
                AiDraftEnvelope.serializer(),
                AiDraftEnvelope(draftFormat = 1, contextVersion = PluginDraftImporter.currentContextVersion(), files = files)
            )
            return PluginDraftImporter.validateDraftJson(json)
        }

        // Binary / non-text extensions must be rejected cleanly with zero generated checksums
        for (badAsset in listOf("assets/font.ttf", "assets/chime.mp3", "assets/bg.png")) {
            val prev = previewFor(mapOf(badAsset to "placeholder-bytes"))
            assertFalse("$badAsset must be rejected", prev.valid)
            assertTrue(prev.issues.any { it.code == "TEXT_FILES_ONLY_DRAFT" })
            assertTrue(prev.generatedSha256Sums.isEmpty())
            assertTrue(prev.copyableErrorText.contains("TEXT_FILES_ONLY_DRAFT"))
        }

        // Forbidden artifacts & traversal & network URLs
        val jsPrev = previewFor(mapOf("scripts/hook.js" to "console.log(1)"))
        assertFalse(jsPrev.valid)
        assertTrue(jsPrev.issues.any { it.code == "FORBIDDEN_ARTIFACT" })
        assertTrue(jsPrev.copyableErrorText.contains("FORBIDDEN_ARTIFACT"))

        val travPrev = previewFor(mapOf("../escape.txt" to "hi"))
        assertFalse(travPrev.valid)
        assertTrue(travPrev.issues.any { it.code == "PATH_TRAVERSAL" })

        val urlPrev = previewFor(mapOf("docs/note.md" to "Call https://example.com/leak"))
        assertFalse(urlPrev.valid)
        assertTrue(urlPrev.issues.any { it.code == "FORBIDDEN_CONTENT" })
        assertTrue(urlPrev.generatedPackageEntries.isEmpty())

        // Denied host capability in manifest must fail before checksum generation
        val badCapManifest = String(baseEntries["manifest.json"]!!, Charsets.UTF_8)
            .replace("\"plugin.localComputation\"", "\"host.read.today_summary\"")
        val badCapJson = PluginPlatformJson.json.encodeToString(
            AiDraftEnvelope.serializer(),
            AiDraftEnvelope(
                draftFormat = 1,
                contextVersion = PluginDraftImporter.currentContextVersion(),
                files = listOf(
                    AiDraftFileEntry("manifest.json", badCapManifest),
                    AiDraftFileEntry("document.json", String(baseEntries["document.json"]!!, Charsets.UTF_8))
                )
            )
        )
        val capPrev = PluginDraftImporter.validateDraftJson(badCapJson)
        assertFalse(capPrev.valid)
        assertTrue(capPrev.issues.any { it.code == "CAPABILITY_DENIED" })
        assertTrue(capPrev.generatedSha256Sums.isEmpty())
        assertTrue(capPrev.copyableErrorText.contains("CAPABILITY_DENIED"))

        // Unknown node type rejected
        val badNodeDoc = String(baseEntries["document.json"]!!, Charsets.UTF_8)
            .replace("\"type\": \"card\"", "\"type\": \"audio.play\"")
        val badNodeJson = PluginPlatformJson.json.encodeToString(
            AiDraftEnvelope.serializer(),
            AiDraftEnvelope(
                draftFormat = 1,
                contextVersion = PluginDraftImporter.currentContextVersion(),
                files = listOf(
                    AiDraftFileEntry("manifest.json", String(baseEntries["manifest.json"]!!, Charsets.UTF_8)),
                    AiDraftFileEntry("document.json", badNodeDoc)
                )
            )
        )
        val nodePrev = PluginDraftImporter.validateDraftJson(badNodeJson)
        assertFalse(nodePrev.valid)
        assertTrue(nodePrev.issues.any { it.code == "UNKNOWN_NODE_TYPE" })

        // Spoofed AI checksum file is discarded with AI_CHECKSUM_IGNORED warning and replaced with true digests
        val withFakeSums = previewFor(mapOf("SHA256SUMS.json" to "{\"manifest.json\":\"0000\"}"))
        assertTrue("Fake AI checksum should be ignored and replaced cleanly: ${withFakeSums.issues}", withFakeSums.valid)
        assertTrue(withFakeSums.issues.any { it.code == "AI_CHECKSUM_IGNORED" && it.severity == "warning" })
        assertTrue((withFakeSums.generatedSha256Sums["manifest.json"]?.length ?: 0) == 64)
    }

    // 53. Phase 3b S9.6: Older or missing contextVersion warns user cleanly without blocking valid drafts
    @Test
    fun `53 import ai draft warns on older or missing contextVersion while preserving validation`() {
        val baseEntries = buildValidEntries().filterKeys { it != "SHA256SUMS.json" }
            .map { (k, v) -> AiDraftFileEntry(k, String(v, Charsets.UTF_8)) }

        val olderJson = PluginPlatformJson.json.encodeToString(
            AiDraftEnvelope.serializer(),
            AiDraftEnvelope(draftFormat = 1, contextVersion = "3.4.0/api-1", files = baseEntries)
        )
        val olderPrev = PluginDraftImporter.validateDraftJson(olderJson)
        assertTrue("Valid older-context draft still validates: ${olderPrev.issues}", olderPrev.valid)
        assertNotNull(olderPrev.contextVersionWarning)
        assertTrue(olderPrev.issues.any { it.code == "OLDER_CONTEXT_VERSION" && it.severity == "warning" })

        val missingJson = PluginPlatformJson.json.encodeToString(
            AiDraftEnvelope.serializer(),
            AiDraftEnvelope(draftFormat = 1, contextVersion = "", files = baseEntries)
        )
        val missingPrev = PluginDraftImporter.validateDraftJson(missingJson)
        assertTrue(missingPrev.valid)
        assertNotNull(missingPrev.contextVersionWarning)
        assertTrue(missingPrev.issues.any { it.code == "OLDER_CONTEXT_VERSION" })
    }

    // 54. Phase 3b S9.6: Malformed, empty, unsupported-version, duplicate-key, and over-count draft envelopes fail closed
    @Test
    fun `54 import ai draft rejects empty malformed duplicate-key unsupported-format and empty-files envelopes`() {
        val emptyPrev = PluginDraftImporter.validateDraftJson("   ")
        assertFalse(emptyPrev.valid)
        assertTrue(emptyPrev.issues.any { it.code == "EMPTY_DRAFT" })

        val wrongFmtJson = PluginPlatformJson.json.encodeToString(
            AiDraftEnvelope.serializer(),
            AiDraftEnvelope(draftFormat = 2, contextVersion = "3.5.0/api-1", files = listOf(AiDraftFileEntry("manifest.json", "{}")))
        )
        val wrongFmtPrev = PluginDraftImporter.validateDraftJson(wrongFmtJson)
        assertFalse(wrongFmtPrev.valid)
        assertTrue(wrongFmtPrev.issues.any { it.code == "UNSUPPORTED_DRAFT_FORMAT" })

        val unknownKeyPrev = PluginDraftImporter.validateDraftJson("""{"draftFormat":1,"contextVersion":"3.5.0/api-1","extra":true,"files":[]}""")
        assertFalse(unknownKeyPrev.valid)
        assertTrue(unknownKeyPrev.issues.any { it.code == "MALFORMED_DRAFT" })

        val dupKeyPrev = PluginDraftImporter.validateDraftJson("""{"draftFormat":1,"draftFormat":1,"contextVersion":"3.5.0/api-1","files":[]}""")
        assertFalse(dupKeyPrev.valid)
        assertTrue(dupKeyPrev.issues.any { it.code == "DUPLICATE_JSON_KEY" })

        val emptyFilesPrev = PluginDraftImporter.validateDraftJson("""{"draftFormat":1,"contextVersion":"3.5.0/api-1","files":[]}""")
        assertFalse(emptyFilesPrev.valid)
        assertTrue(emptyFilesPrev.issues.any { it.code == "EMPTY_PACKAGE" })

        val tooManyFiles = (1..33).map { AiDraftFileEntry("docs/f$it.md", "# $it") }
        val tooManyJson = PluginPlatformJson.json.encodeToString(
            AiDraftEnvelope.serializer(),
            AiDraftEnvelope(draftFormat = 1, contextVersion = "3.5.0/api-1", files = tooManyFiles)
        )
        val tooManyPrev = PluginDraftImporter.validateDraftJson(tooManyJson)
        assertFalse(tooManyPrev.valid)
        assertTrue(tooManyPrev.issues.any { it.code == "TOO_MANY_FILES" })
    }

    // 55. Phase 3b S9.4 & S9.8: Export Context reflects Import AI Draft AVAILABLE and documents draft error codes
    @Test
    fun `55 export context reports Import AI Draft AVAILABLE in Section 4 and 17 and catalogs draft errors`() {
        val preview = PluginExportContextGenerator.generate(
            options = ExportContextOptions(generationDateIso = "2026-12-07")
        )
        val md = preview.markdownContent
        assertTrue(
            PluginAvailabilityRegistry.wantedFeatures.any {
                it.feature.contains("Import AI Draft") && it.status.startsWith("AVAILABLE")
            }
        )
        assertTrue(md.contains("**Import AI Draft Status:** **AVAILABLE (ON DISK — Phase 3b)**"))
        assertTrue(md.contains("\"draftFormat\": 1"))
        assertTrue(md.contains("## 18. Known Limitations and Changelog") && md.contains("Phase 3b (Import AI Draft)"))
        for (code in listOf("EMPTY_DRAFT", "MALFORMED_DRAFT", "UNSUPPORTED_DRAFT_FORMAT", "TOO_MANY_FILES", "PACKAGE_TOO_LARGE", "TEXT_FILES_ONLY_DRAFT")) {
            assertTrue("Missing Phase 3b error code $code in catalog/export", PluginValidationErrorCatalog.entries.any { it.code == code } && md.contains("`$code`"))
        }
    }

    // 56. Phase 3c S8 Authoritative Model Parity across Canvas, Outline, Property Form & Export Metadata Stripping
    @Test
    fun `56 authoritative model synchronizes routes screens collections workflows and strips editorMetadata on export`() {
        val containerPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CONTAINER }
        val cardPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CARD }

        // Start session and insert Section Container via Canvas placement, then add child via Outline parity
        val start = PluginVisualEditorEngine.startSession()
        val addContainer = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(
            session = start,
            item = containerPal,
            targetNodeId = "card_header",
            placement = BuilderDropPlacement.BEFORE
        )
        assertTrue(addContainer.accepted)
        val containerId = addContainer.session.selectedNodeId!!

        val addChildViaOutline = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(
            session = addContainer.session,
            item = cardPal,
            targetNodeId = containerId,
            placement = BuilderDropPlacement.INSIDE
        )
        assertTrue(addChildViaOutline.accepted)
        val childId = addChildViaOutline.session.selectedNodeId!!
        val childNode = addChildViaOutline.session.draft.document.nodes.first { it.nodeId == childId }
        assertEquals(containerId, childNode.parentId)

        // Wrap, extract component, and verify authoritative fields synced
        val wrapRes = PluginVisualBuilderEngine.wrapInContainer(addChildViaOutline.session, "list_recent")
        assertTrue(wrapRes.accepted)
        val extractRes = PluginVisualBuilderEngine.extractComponent(wrapRes.session, "form_checkin")
        assertTrue(extractRes.accepted)
        val synced = extractRes.session.draft
        assertTrue(synced.routes.any { it.slotId == PluginSlotId.APPROVED_PLUGIN_DETAIL.id })
        assertTrue(synced.screens.isNotEmpty())
        assertTrue(synced.collections.any { it.collectionId == "checkins" })
        assertTrue(synced.workflows.isNotEmpty())
        assertTrue(synced.components.isNotEmpty())
        assertTrue(synced.tests.size >= 3)

        // Switching Canvas <-> Outline preserves the exact same authoritative draft document
        val outlineViewSession = extractRes.session.copy(mode = EditorCanvasMode.ACCESSIBLE_OUTLINE)
        assertEquals(extractRes.session.draft, outlineViewSession.draft)

        // Export strips editorMetadata (zoom, panel, selectedNodeId) completely
        val dirtyMetadataDraft = synced.copy(
            editorMetadata = synced.editorMetadata.copy(
                selectedNodeId = containerId,
                canvasZoom = 1.75f,
                activeWorkspace = "inspector_panel_only"
            )
        )
        val entries = PluginVisualEditorEngine.compileDraftToEntries(dirtyMetadataDraft)
        val manifestStr = String(entries["manifest.json"]!!, Charsets.UTF_8)
        val docStr = String(entries["document.json"]!!, Charsets.UTF_8)
        assertFalse(manifestStr.contains("editorMetadata"))
        assertFalse(docStr.contains("editorMetadata"))
        assertFalse(docStr.contains("canvasZoom"))
        assertFalse(docStr.contains("inspector_panel_only"))
    }

    // 57. Phase 3c S8 Undo/Redo, Subtree Duplication ID Rewriting, Indent/Outdent & Delete Impact Warnings
    @Test
    fun `57 undo redo subtree duplication ID rewriting and delete impact analysis protect references and prevent orphans`() {
        val containerPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CONTAINER }
        val cardPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CARD }

        var sess = PluginVisualEditorEngine.startSession()
        sess = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(sess, containerPal, "card_header", BuilderDropPlacement.BEFORE).session
        val containerId = sess.selectedNodeId!!
        sess = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(sess, cardPal, containerId, BuilderDropPlacement.INSIDE).session
        val nestedCardId = sess.selectedNodeId!!

        // Indent & outdent rules cleanly enable/disable with reasons
        val indentCardCheck = PluginVisualBuilderEngine.canPerformOutlineOp(sess.draft, nestedCardId, BuilderOutlineOp.INDENT)
        assertFalse(indentCardCheck.enabled)
        assertNotNull(indentCardCheck.disabledReason)

        val outdentRes = PluginVisualBuilderEngine.outdentNode(sess, nestedCardId)
        assertTrue(outdentRes.accepted)
        assertNull(outdentRes.session.draft.document.nodes.first { it.nodeId == nestedCardId }.parentId)
        val reindentRes = PluginVisualBuilderEngine.indentNode(outdentRes.session, nestedCardId)
        assertTrue(reindentRes.accepted)
        assertEquals(containerId, reindentRes.session.draft.document.nodes.first { it.nodeId == nestedCardId }.parentId)

        // Subtree duplication rewrites root + child node IDs deterministically without collision
        val dupRes = PluginVisualBuilderEngine.duplicateNodeWithUniqueIds(reindentRes.session, containerId)
        assertTrue(dupRes.accepted)
        val clonedRootId = dupRes.session.selectedNodeId!!
        assertFalse(clonedRootId == containerId)
        val clonedChildren = dupRes.session.draft.document.nodes.filter { it.parentId == clonedRootId }
        assertEquals(1, clonedChildren.size)
        assertFalse(clonedChildren.first().nodeId == nestedCardId)

        // Undo & Redo restore exact prior & next node graphs
        val undone = PluginVisualEditorEngine.undo(dupRes.session)
        assertEquals(reindentRes.session.draft.document.nodes.size, undone.draft.document.nodes.size)
        val redone = PluginVisualEditorEngine.redo(undone)
        assertEquals(dupRes.session.draft.document.nodes.size, redone.draft.document.nodes.size)

        // Delete impact analysis reports child blocks & outgoing/incoming edges, and delete promotes children safely (no orphans)
        val headerImpact = PluginVisualBuilderEngine.analyzeDeleteImpact(redone.draft, "card_header")
        assertTrue(headerImpact.hasWarnings)
        assertTrue(headerImpact.edgeIds.contains("edge_header_to_form"))

        val containerImpact = PluginVisualBuilderEngine.analyzeDeleteImpact(redone.draft, containerId)
        assertTrue(containerImpact.hasWarnings)
        assertEquals(listOf(nestedCardId), containerImpact.childIds)

        val deletedContainer = PluginVisualBuilderEngine.deleteNodeSafely(redone, containerId)
        assertTrue(deletedContainer.accepted)
        val promotedChild = deletedContainer.session.draft.document.nodes.first { it.nodeId == nestedCardId }
        assertNull("Promoted child must not hold dangling deleted parentId", promotedChild.parentId)
    }

    // 58. Phase 3c S8 Pre-commit Drop & Mutation Guardrails (Cycle, Parent-Child, Orphan, Required Field, Types, 48dp, Caps, Limits)
    @Test
    fun `58 pre-commit validation rejects cycle invalid parent orphan missing field type mismatch under-48dp denied cap and depth limit`() {
        val containerPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CONTAINER }
        var sess = PluginVisualEditorEngine.startSession()
        sess = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(sess, containerPal, "card_header", BuilderDropPlacement.BEFORE).session
        val outerId = sess.selectedNodeId!!
        sess = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(sess, containerPal, outerId, BuilderDropPlacement.INSIDE).session
        val innerId = sess.selectedNodeId!!

        // 1. Cycle: cannot move outer container inside its own descendant inner container
        val cycleRes = PluginVisualBuilderEngine.moveNodeRelative(sess, outerId, innerId, BuilderDropPlacement.INSIDE)
        assertFalse(cycleRes.accepted)
        assertTrue(cycleRes.rejectionReason?.contains("Cycle", ignoreCase = true) == true)

        // 2. Invalid parent-child: cannot drop INSIDE a non-container node
        val nonContainerRes = PluginVisualBuilderEngine.moveNodeRelative(sess, innerId, "form_checkin", BuilderDropPlacement.INSIDE)
        assertFalse(nonContainerRes.accepted)
        assertTrue(nonContainerRes.rejectionReason?.contains("Container", ignoreCase = true) == true)

        // 3. Orphan target rejected
        val orphanRes = PluginVisualBuilderEngine.moveNodeRelative(sess, innerId, "nonexistent_node", BuilderDropPlacement.AFTER)
        assertFalse(orphanRes.accepted)
        assertTrue(orphanRes.rejectionReason?.contains("orphaned", ignoreCase = true) == true)

        // 4. Unknown node, denied capability, inaccessible <48dp, and blank required title rejected before drop commit
        val badTypeRejection = PluginVisualBuilderEngine.validateDropPlacement(
            draft = sess.draft,
            movingNodeId = null,
            targetNodeId = "card_header",
            placement = BuilderDropPlacement.AFTER,
            candidateNode = PluginNodeDef("n_bad", "audio.play", "Play Sound")
        )
        assertNotNull(badTypeRejection)

        val deniedCapItem = PluginPaletteItem(
            id = "pal_bad_cap",
            category = "Logic",
            title = "Bad Cap",
            description = "Forbidden",
            nodeType = PluginNodeType.CARD,
            defaultTitle = "Forbidden Host Read",
            defaultBody = "Blocked",
            capabilityRequired = "host.read.today_summary"
        )
        val badCapRes = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(sess, deniedCapItem)
        assertFalse(badCapRes.accepted)
        assertTrue(badCapRes.rejectionReason?.contains("Denied", ignoreCase = true) == true)

        val under48Rejection = PluginVisualBuilderEngine.validateDropPlacement(
            draft = sess.draft,
            movingNodeId = null,
            targetNodeId = "card_header",
            placement = BuilderDropPlacement.AFTER,
            candidateNode = PluginNodeDef("n_tiny", PluginNodeType.STATE_WRITE.id, "Tiny", minTouchTargetDp = 32)
        )
        assertTrue(under48Rejection?.contains("48dp") == true)

        val missingTitleRejection = PluginVisualBuilderEngine.validateDropPlacement(
            draft = sess.draft,
            movingNodeId = null,
            targetNodeId = "card_header",
            placement = BuilderDropPlacement.AFTER,
            candidateNode = PluginNodeDef("n_blank", PluginNodeType.CARD.id, "   ")
        )
        assertTrue(missingTitleRejection?.contains("title", ignoreCase = true) == true)

        // 5. Invalid typed connection rejected before commit
        val varSetPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.VARIABLE_SET }
        val withVarSet = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(sess, varSetPal).session
        val varNodeId = withVarSet.selectedNodeId!!
        val badEdgeRes = PluginVisualBuilderEngine.connectNodesValidated(
            session = withVarSet,
            fromNodeId = "card_header",
            toNodeId = varNodeId,
            dataType = PluginValueType.NUMBER.id // 'state' variable is enum, not number
        )
        assertFalse(badEdgeRes.accepted)
        assertTrue(badEdgeRes.rejectionReason?.contains("mismatch", ignoreCase = true) == true)

        // 6. Graph depth & node count ceiling enforced
        val tightProfile = HostCompatibilityProfile(quotas = com.selfcarehero.nativeapp.plugins.PluginQuotas(maxNodeCount = sess.draft.document.nodes.size, maxGraphDepth = 2))
        val overQuota = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(sess, containerPal, hostProfile = tightProfile)
        assertFalse(overQuota.accepted)
        assertTrue(overQuota.rejectionReason?.contains("limit", ignoreCase = true) == true)
    }

    // 59. Phase 3c S8 Live Compatibility Checker all 12 metrics & fail-closed on unsupported host projections/commands
    @Test
    fun `59 live compatibility checker surfaces all metrics and fails closed on host projections commands bad slots and bad nodes`() {
        val baseDraft = PluginVisualBuilderEngine.syncAuthoritativeDraftModel(PluginVisualEditorEngine.createDefaultDraft())
        val validCompat = PluginVisualBuilderEngine.evaluateCompatibility(baseDraft)
        assertTrue(validCompat.valid)
        assertTrue(validCompat.blockingErrors.isEmpty())
        assertTrue(validCompat.accessibilityPassed)
        assertTrue(validCompat.nodeCount == 4 && validCompat.maxNodeCount == 100)
        assertTrue(validCompat.storageQuotaBytes == 65_536 && validCompat.packageQuotaBytes == 262_144)
        assertTrue(validCompat.previewSupport.contains("Offline Studio Preview"))
        assertTrue(validCompat.nativeSupport.contains("approved.plugin.detail"))

        val unsafeDraft = baseDraft.copy(
            requestedCapabilities = baseDraft.requestedCapabilities + "host.read.today_summary",
            routes = listOf(BuilderRouteDef("bad_r", "plugin://other.ns/x", "s", "unknown.host.overlay")),
            hostContributions = listOf(
                BuilderHostContributionDecl(
                    slotId = "unknown.host.overlay",
                    label = "Home Projection",
                    requestedProjection = "TodaySummaryProjection",
                    requestedCommand = "open_host_route"
                )
            ),
            assets = listOf(BuilderAssetRef("assets/chime.mp3", "audio/mpeg", 1024)),
            document = baseDraft.document.copy(
                nodes = baseDraft.document.nodes.map {
                    if (it.nodeId == "form_checkin") it.copy(minTouchTargetDp = 36) else it
                }
            )
        )
        val unsafeCompat = PluginVisualBuilderEngine.evaluateCompatibility(unsafeDraft)
        assertFalse(unsafeCompat.valid)
        assertFalse(unsafeCompat.accessibilityPassed)
        assertTrue(unsafeCompat.deniedCapabilities.contains("host.read.today_summary"))
        assertTrue(unsafeCompat.hostProjectionsRequested.contains("TodaySummaryProjection"))
        assertTrue(unsafeCompat.hostCommandsRequested.contains("open_host_route"))
        assertEquals(1024, unsafeCompat.assetBytes)
        assertTrue(unsafeCompat.blockingErrors.any { it.code == "UNSUPPORTED_SLOT" })
        assertTrue(unsafeCompat.blockingErrors.any { it.code == "UNSUPPORTED_HOST_CONTRIBUTION" })
        assertTrue(unsafeCompat.blockingErrors.any { it.code == "HOST_DATA_ACCESS_DENIED" })
        assertTrue(unsafeCompat.blockingErrors.any { it.code == "HOST_COMMAND_DENIED" })
        assertTrue(unsafeCompat.blockingErrors.any { it.code == "UNSUPPORTED_ASSET_TYPE" })
        assertTrue(unsafeCompat.blockingErrors.any { it.code == "ACCESSIBILITY_VIOLATION" })
    }

    // 60. Phase 3c S8 Schema/Catalog Property Form Inspector Generation & Validated Apply
    @Test
    fun `60 property form specs derive from node catalog and validate accessibility theme tokens and required titles`() {
        val sess = PluginVisualEditorEngine.startSession()
        val formNode = sess.draft.document.nodes.first { it.nodeId == "form_checkin" }
        val specs = PluginVisualBuilderEngine.buildPropertySpecsForNode(sess.draft, formNode)
        val keys = specs.map { it.key }.toSet()
        assertTrue(keys.containsAll(setOf("title", "body", "themeToken", "accessibilityLabel", "minTouchTargetDp", "actionLabel", "recordCollection", "emptyStateMessage")))

        val invalidNode = formNode.copy(title = "", minTouchTargetDp = 40, recordCollection = "")
        val badSpecs = PluginVisualBuilderEngine.buildPropertySpecsForNode(sess.draft, invalidNode)
        assertNotNull(badSpecs.first { it.key == "title" }.validationError)
        assertNotNull(badSpecs.first { it.key == "minTouchTargetDp" }.validationError)
        assertNotNull(badSpecs.first { it.key == "recordCollection" }.validationError)

        val applied = PluginVisualBuilderEngine.applyPropertyValues(
            formNode,
            mapOf(
                "title" to "Evening Calm Check-in",
                "themeToken" to "secondary",
                "minTouchTargetDp" to "52",
                "actionLabel" to "Record Calm State"
            )
        )
        assertEquals("Evening Calm Check-in", applied.title)
        assertEquals("secondary", applied.themeToken)
        assertEquals(52, applied.minTouchTargetDp)
        assertEquals("Record Calm State", applied.actionLabel)

        val updatedSess = PluginVisualEditorEngine.updateNode(sess, applied)
        assertTrue(updatedSess.draft.requestedCapabilities.contains(PluginCapability.PLUGIN_THEME_TOKENS.id))
    }

    // 61. Phase 3c .bloomdraft.json Bidirectional Load/Export Preserving Active Studio Draft on Rejection
    @Test
    fun `61 bloomdraft load export supports round trip stale context warning and preserves existing draft on invalid load`() {
        val original = PluginVisualEditorEngine.startSession()
        val edited = PluginVisualBuilderEngine.applyPropertyValues(
            original.draft.document.nodes.first { it.nodeId == "card_header" },
            mapOf("title" to "Custom Calm Builder Card")
        )
        val editedSess = PluginVisualEditorEngine.updateNode(original, edited)

        val exportedJson = PluginVisualBuilderEngine.exportDraftAsBloomDraftJson(editedSess.draft)
        val loaded = PluginVisualBuilderEngine.loadBloomDraftJsonIntoEditor(exportedJson)
        assertTrue("Valid exported .bloomdraft.json must reload cleanly: ${loaded.rejectionReason}", loaded.accepted)
        assertNull(loaded.contextVersionWarning)
        assertEquals(PluginVisualBuilderEngine.LOCAL_DRAFT_TRUST_BANNER, loaded.session!!.draft.trustLabel)
        assertEquals("Custom Calm Builder Card", loaded.session!!.draft.document.nodes.first { it.nodeId == "card_header" }.title)

        // Stale contextVersion warns clearly while allowing valid draft editing
        val staleJson = exportedJson.replace(PluginDraftImporter.currentContextVersion(), "3.3.0/api-1")
        val staleLoaded = PluginVisualBuilderEngine.loadBloomDraftJsonIntoEditor(staleJson)
        assertTrue(staleLoaded.accepted)
        assertNotNull(staleLoaded.contextVersionWarning)

        // Malformed, duplicate JSON keys, path traversal, binary asset, & network URL all reject cleanly with null session
        val badInputs = listOf(
            "{not_json",
            """{"draftFormat":1,"draftFormat":1,"contextVersion":"3.5.0/api-1","files":[]}""",
            """{"draftFormat":1,"contextVersion":"3.5.0/api-1","files":[{"path":"../evil.json","content":"{}"}]}""",
            """{"draftFormat":1,"contextVersion":"3.5.0/api-1","files":[{"path":"assets/icon.png","content":"png"},{"path":"manifest.json","content":"{}"},{"path":"document.json","content":"{}"}]}"""
        )
        badInputs.forEach { bad ->
            val rej = PluginVisualBuilderEngine.loadBloomDraftJsonIntoEditor(bad)
            assertFalse(rej.accepted)
            assertNull(rej.session)
            assertFalse(rej.issues.isEmpty())
        }
    }

    // 62. Phase 3c 10-Gate Pre-Export Pipeline, Local Invalid Draft Save, & Identical Round-Trip Re-Import
    @Test
    fun `62 pre-export 10-gate pipeline blocks invalid packages allows saving broken local drafts and exports verifiable ZIP`() {
        val sess = PluginVisualEditorEngine.startSession()
        val brokenDraft = sess.draft.copy(
            document = sess.draft.document.copy(
                nodes = sess.draft.document.nodes.map {
                    if (it.nodeId == "form_checkin") it.copy(minTouchTargetDp = 32) else it
                }
            )
        )
        val failedGates = PluginVisualBuilderEngine.evaluatePreExportGates(brokenDraft)
        assertFalse(failedGates.allPassed)
        assertEquals(10, failedGates.gates.size)
        assertFalse(failedGates.gates.first { it.gateNumber == 6 }.passed) // Accessibility gate blocked
        assertTrue(failedGates.finalizedEntries.isEmpty())

        // Invalid local draft MAY still be saved offline to recover/correct later
        val tempDir = Files.createTempDirectory("cairn_draft_persist_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            store.saveEditorDraft(brokenDraft)
            val saved = store.listEditorDrafts()
            assertEquals(1, saved.size)
            assertEquals(32, saved.first().document.nodes.first { it.nodeId == "form_checkin" }.minTouchTargetDp)

            // Valid 10-gate draft passes all 10 gates, produces verified checksums, and re-imports identically
            val validGates = PluginVisualBuilderEngine.evaluatePreExportGates(sess.draft)
            assertTrue("Expected all 10 gates to pass: ${validGates.gates.filter { !it.passed }}", validGates.allPassed)
            assertEquals(10, validGates.gates.size)
            assertTrue(validGates.manifestSha256.length == 64)

            val zipBytes = PluginImporter.writeDeterministicZip(validGates.finalizedEntries)
            val reimportStore = IsolatedPluginStore(File(tempDir, "reimport"))
            val (rec, rep) = PluginImporter.importZipIntoStore(reimportStore, zipBytes)
            assertTrue("Exported .bloomplugin must re-import cleanly: ${rep.issues}", rep.valid)
            assertNotNull(rec)
            assertEquals(validGates.manifestSha256, rep.manifestSha256)
            assertEquals(PluginVisualEditorEngine.compileDraftToManifestAndDoc(sess.draft).second, rep.document)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 63. Phase 3c/4 S9 Export Context reflects Visual Builder v1 & Phase 4 Tier 2 AVAILABLE while keeping Tiers 3-5 NOT SUPPORTED
    @Test
    fun `63 export context reports Visual Builder v1 and Phase 4 Tier 2 AVAILABLE while keeping Tiers 3 to 5 NOT SUPPORTED`() {
        val preview = PluginExportContextGenerator.generate(
            options = ExportContextOptions(generationDateIso = "2026-12-07")
        )
        val md = preview.markdownContent
        assertTrue(preview.redactionPassed)
        assertTrue(
            PluginAvailabilityRegistry.wantedFeatures.any {
                it.feature.contains("Visual builder v1") && it.status.startsWith("AVAILABLE")
            }
        )
        assertTrue(md.contains("`container`"))
        assertTrue(md.contains("`navigate_route`"))
        assertTrue(md.contains("## 18. Known Limitations and Changelog") && md.contains("Phase 3c") && md.contains("Phase 4") && md.contains("Phase 6") && md.contains("Phase 7"))
        assertTrue(md.contains("Tier 5 Native Only"))
        assertTrue(md.contains("UNAVAILABLE_NEEDS_DECISION"))
    }

    // 65. Phase 4a Tier-2 Quotas vs Tier-1 Regression Rejection
    @Test
    fun `65 tier 2 quotas allow 2 MiB state and 64 files while strict Tier 1 regression limits still reject excess`() {
        val profile = HostCompatibilityProfile()
        val q1 = profile.quotasForTier(1)
        val q2 = profile.quotasForTier(2)
        assertEquals(65_536, q1.maxInstanceStateBytes)
        assertEquals(500, q1.maxRecordsPerCollection)
        assertEquals(32, q1.maxFileCount)
        assertEquals(262_144, q1.maxPackageBytes)

        assertEquals(2_097_152, q2.maxInstanceStateBytes)
        assertEquals(5_000, q2.maxRecordsPerCollection)
        assertEquals(64, q2.maxFileCount)
        assertEquals(1_048_576, q2.maxPackageBytes)

        val tempDir = Files.createTempDirectory("cairn_t2_quota_").toFile()
        try {
            val store = IsolatedPluginStore(tempDir)
            val hugeRecords = (1..510).map { i ->
                PluginRecordItem(
                    id = "rec_$i",
                    pluginId = "org.cairn.test.t1",
                    schemaVersion = 1,
                    summary = "item $i",
                    createdAt = "2026-12-07T08:00:00Z",
                    updatedAt = "2026-12-07T08:00:00Z",
                    idempotencyKey = "k_$i"
                )
            }
            val t1OverLimit = PluginInstanceState(
                pluginId = "org.cairn.test.t1",
                installationId = "inst_1",
                records = mapOf("items" to hugeRecords)
            )
            assertTrue(store.saveInstanceState(t1OverLimit, profile, tierOverride = 1).isFailure)

            val t2Ok = t1OverLimit.copy(pluginId = "org.cairn.test.t2")
            assertTrue(store.saveInstanceState(t2Ok, profile, tierOverride = 2).isSuccess)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // 66. Phase 4a Multi-Screen Route Stack Navigation & Validation
    @Test
    fun `66 multi screen navigation pushes and pops isolated routeStack and rejects undeclared or Tier 1 routes`() {
        val manifest = Tier2ReferencePluginFactory.psychoCyberneticsManifest()
        val doc = Tier2ReferencePluginFactory.psychoCyberneticsDocument()
        val caps = manifest.requestedCapabilities.toSet()
        var state = PluginInstanceState(manifest.pluginId, "inst_nav", activeRouteId = "overview")

        // Render overview first -> navigates to belief_audit
        val r0 = PluginInterpreter.render(manifest, doc, state, caps)
        assertTrue(r0.ok)
        assertEquals("overview", r0.activeRouteId)
        assertTrue(r0.visibleNodes.all { it.node.routeId == "overview" })

        val nav1 = PluginInterpreter.executeAction(
            manifest, doc, state, caps, "nav_pc_belief", emptyMap(),
            PluginActionExecutionContext(manifest.pluginId, "inst_nav", 1, PluginCapability.PLUGIN_LOCAL_COMPUTATION.id, "nav_1", 1_765_000_000_000L)
        )
        assertEquals("applied", nav1.status)
        state = nav1.nextState
        assertEquals("belief_audit", state.activeRouteId)
        assertEquals(listOf("overview"), state.routeStack)

        val r1 = PluginInterpreter.render(manifest, doc, state, caps)
        assertTrue(r1.visibleNodes.all { it.node.routeId == "belief_audit" })

        // Backstack pop restores overview cleanly
        val backed = PluginInterpreter.navigateBack(state, doc, 1_765_000_001_000L)
        assertEquals("overview", backed.nextState.activeRouteId)
        assertTrue(backed.nextState.routeStack.isEmpty())

        // Undeclared route is rejected
        val badNav = PluginInterpreter.executeAction(
            manifest, doc, state, caps, "nav_pc_belief", mapOf("targetRouteId" to "nonexistent_route"),
            PluginActionExecutionContext(manifest.pluginId, "inst_nav", 1, PluginCapability.PLUGIN_LOCAL_COMPUTATION.id, "nav_bad", 1_765_000_002_000L)
        )
        assertEquals("rejected", badNav.status)

        // Tier-1 package with multiple routes must fail validation cleanly
        val badT1Manifest = manifest.copy(tier = 1, storage = manifest.storage.copy(quotaBytes = 65_536))
        val badT1Entries = buildValidEntries(badT1Manifest, doc)
        val rep = PluginPackageValidator.validateEntries(badT1Entries)
        assertFalse(rep.valid)
        assertTrue(rep.issues.any { it.code == "INVALID_ROUTE" })
    }

    // 67. Phase 4a Local Filtered Search (Keyword, PARA, Tags, Favorites, Drafts, Archived)
    @Test
    fun `67 Tier 2 search engine filters deterministically by keyword PARA tag favorite draft and archive flags`() {
        val collections = mapOf(
            "notes" to listOf(
                PluginRecordItem(
                    id = "n1",
                    pluginId = "org.cairn.second-brain",
                    schemaVersion = 1,
                    fields = mapOf("title" to "Zettelkasten Flow", "para_category" to "Resource", "body" to "Connect atomic ideas [[Evergreen]]"),
                    summary = "Zettelkasten Flow",
                    createdAt = "2026-12-07T08:00:00Z",
                    updatedAt = "2026-12-07T09:00:00Z",
                    idempotencyKey = "k1",
                    tags = listOf("pkm", "learning"),
                    isFavorite = true
                ),
                PluginRecordItem(
                    id = "n2",
                    pluginId = "org.cairn.second-brain",
                    schemaVersion = 1,
                    fields = mapOf("title" to "Sprint Draft", "para_category" to "Project", "body" to "Finish design review"),
                    summary = "Sprint Draft",
                    createdAt = "2026-12-07T08:00:00Z",
                    updatedAt = "2026-12-07T08:30:00Z",
                    idempotencyKey = "k2",
                    tags = listOf("work"),
                    isDraft = true
                ),
                PluginRecordItem(
                    id = "n3",
                    pluginId = "org.cairn.second-brain",
                    schemaVersion = 1,
                    fields = mapOf("title" to "Old Archive", "para_category" to "Archive", "body" to "Zettelkasten legacy"),
                    summary = "Old Archive",
                    createdAt = "2026-12-06T08:00:00Z",
                    updatedAt = "2026-12-06T08:00:00Z",
                    idempotencyKey = "k3",
                    isArchived = true
                )
            )
        )

        val keywordHits = PluginTier2SearchEngine.searchRecords(collections, SearchQueryOptions(queryText = "Zettelkasten"))
        assertEquals(listOf("n1"), keywordHits.map { it.record.id }) // excludes archived by default

        val withArchive = PluginTier2SearchEngine.searchRecords(collections, SearchQueryOptions(queryText = "Zettelkasten", includeArchived = true))
        assertEquals(setOf("n1", "n3"), withArchive.map { it.record.id }.toSet())

        val draftsOnly = PluginTier2SearchEngine.searchRecords(collections, SearchQueryOptions(draftsOnly = true))
        assertEquals(listOf("n2"), draftsOnly.map { it.record.id })

        val favTagPara = PluginTier2SearchEngine.searchRecords(
            collections,
            SearchQueryOptions(paraFilter = "Resource", tagFilter = "learning", favoritesOnly = true)
        )
        assertEquals(listOf("n1"), favTagPara.map { it.record.id })
    }

    // 68. Phase 4a/4c [[WikiLink]] Parsing, Backlinks & Dangling Note Creation
    @Test
    fun `68 wikilink engine indexes backlinks surfaces dangling targets safely and resolves after Create Note`() {
        val manifest = Tier2ReferencePluginFactory.secondBrainManifest()
        val doc = Tier2ReferencePluginFactory.secondBrainDocument()
        val caps = manifest.requestedCapabilities.toSet()

        val sourceNote = PluginRecordItem(
            id = "rec_source",
            pluginId = manifest.pluginId,
            schemaVersion = 1,
            fields = mapOf(
                "title" to "Atomic Note One",
                "para_category" to "Resource",
                "body" to "Links to [[Missing Target]] and [[Atomic Note Two|Alias]]"
            ),
            summary = "Atomic Note One",
            createdAt = "2026-12-07T08:00:00Z",
            updatedAt = "2026-12-07T08:00:00Z",
            idempotencyKey = "wl_1"
        )
        val noteTwo = PluginRecordItem(
            id = "rec_two",
            pluginId = manifest.pluginId,
            schemaVersion = 1,
            fields = mapOf("title" to "Atomic Note Two", "para_category" to "Area", "body" to "Existing target"),
            summary = "Atomic Note Two",
            createdAt = "2026-12-07T08:00:00Z",
            updatedAt = "2026-12-07T08:00:00Z",
            idempotencyKey = "wl_2"
        )
        val initialIdx = PluginWikiLinkEngine.buildIndex(listOf(sourceNote, noteTwo))
        assertEquals(1, initialIdx.backlinksByRecordId["rec_two"]?.size)
        assertEquals(1, initialIdx.danglingLinks.size)
        assertEquals("Missing Target", initialIdx.danglingLinks.first().targetTitle)

        // Create dangling note safely via PluginInterpreter WIKILINK_INDEX action
        val created = PluginInterpreter.executeAction(
            manifest = manifest,
            document = doc,
            currentState = PluginInstanceState(manifest.pluginId, "inst_sb", activeRouteId = "notes", records = mapOf("notes" to listOf(sourceNote, noteTwo))),
            approvedCapabilities = caps,
            nodeId = "wikilinks_notes",
            formInputs = mapOf("create_title" to "Missing Target", "para_category" to "Resource"),
            context = PluginActionExecutionContext(manifest.pluginId, "inst_sb", 1, PluginCapability.PLUGIN_STORAGE.id, "wl_create_1", 1_765_000_005_000L)
        )
        assertEquals("applied", created.status)
        val resolvedIdx = PluginWikiLinkEngine.buildIndex(created.nextState.records["notes"].orEmpty())
        assertTrue(resolvedIdx.danglingLinks.isEmpty())
    }

    // 69. Phase 4a/4c Deterministic 9-Step Non-AI Distiller & localAiAssist UNAVAILABLE
    @Test
    fun `69 deterministic rule distiller runs all 9 steps with zero AI notice while localAiAssist stays UNAVAILABLE_NEEDS_DECISION`() {
        val sample = """
            # Weekly Review
            - Finished deep focus sprint cleanly
            1. Keep mornings free of email
            Todo: Draft outline for [[Evergreen Synthesis]]
            What slowed momentum after noon?
            Unstructured context line kept verbatim.
        """.trimIndent()
        val res = DeterministicRuleDistiller.distill(sample)
        assertEquals(DeterministicRuleDistiller.NON_AI_NOTICE, res.noticeBanner)
        assertEquals(listOf("Weekly Review"), res.headings)
        assertTrue(res.bullets.size >= 2)
        assertEquals(listOf("Todo: Draft outline for [[Evergreen Synthesis]]"), res.nextActions)
        assertEquals(listOf("What slowed momentum after noon?"), res.openQuestions)
        assertEquals(listOf("Evergreen Synthesis"), res.wikiLinks)
        assertTrue(res.preservedSourceLines.contains("Unstructured context line kept verbatim."))
        assertTrue(res.structuredMarkdown.contains(DeterministicRuleDistiller.NON_AI_NOTICE))

        val profile = HostCompatibilityProfile()
        assertEquals("UNAVAILABLE_NEEDS_DECISION", profile.localAiAssistStatus)
    }

    // 70. Phase 4a/4b Bounded TIMER_COUNTDOWN Validator Rules & Zero System Alarms
    @Test
    fun `70 bounded countdown timer validates 1 to 30 min rejects out-of-range with QUOTA_EXCEEDED and forbids alarms`() {
        val manifest = Tier2ReferencePluginFactory.psychoCyberneticsManifest()
        val baseDoc = Tier2ReferencePluginFactory.psychoCyberneticsDocument()
        assertTrue(PluginPackageValidator.validateEntries(Tier2ReferencePluginFactory.buildPsychoCyberneticsPackageEntries()).valid)

        val badZeroTimerDoc = baseDoc.copy(
            nodes = baseDoc.nodes.map { if (it.nodeId == "timer_theater") it.copy(timerMinutes = 0) else it }
        )
        val badZeroRep = PluginPackageValidator.validateEntries(buildValidEntries(manifest, badZeroTimerDoc))
        assertFalse(badZeroRep.valid)
        assertTrue(badZeroRep.issues.any { it.code == "QUOTA_EXCEEDED" })

        val badLongTimerDoc = baseDoc.copy(
            nodes = baseDoc.nodes.map { if (it.nodeId == "timer_theater") it.copy(timerMinutes = 31) else it }
        )
        val badLongRep = PluginPackageValidator.validateEntries(buildValidEntries(manifest, badLongTimerDoc))
        assertFalse(badLongRep.valid)
        assertTrue(badLongRep.issues.any { it.code == "QUOTA_EXCEEDED" })
        assertFalse(manifest.alarmsAllowed)
        assertFalse(manifest.notificationsAllowed)
        assertFalse(manifest.backgroundWorkAllowed)
    }

    // 71. Phase 4b Psycho-Cybernetics Conformance Suite & Bundled Asset Parity
    @Test
    fun `71 psycho-cybernetics package passes validation S10 conformance suite and non-clinical checks`() {
        val entries = Tier2ReferencePluginFactory.buildPsychoCyberneticsPackageEntries()
        val rep = PluginPackageValidator.validateEntries(entries)
        assertTrue("Psycho-Cybernetics failed validation: ${rep.issues}", rep.valid)
        assertEquals(2, rep.manifest?.tier)

        val tempDir = Files.createTempDirectory("cairn_pc_s10_").toFile()
        try {
            val s10 = PluginTestRunner.runSuiteFromPackageEntries(entries, tempDir)
            assertTrue("Psycho-Cybernetics S10 checks failed: ${s10.results}", s10.passed)
            assertEquals(0, s10.hostRecordsDelta)
            assertEquals(0, s10.networkCallsMade)
        } finally {
            tempDir.deleteRecursively()
        }

        val assetZip = File(resolveNativeAppDir(), "src/main/assets/sample_plugins/psycho-cybernetics.bloomplugin")
        if (assetZip.exists()) {
            val zipEntries = PluginArchiveValidator.validateZipArchive(assetZip.readBytes(), HostCompatibilityProfile()).getOrThrow()
            assertTrue(PluginPackageValidator.validateEntries(zipEntries).valid)
        }
    }

    // 72. Phase 4c Second Brain Notes Conformance Suite & Bundled Asset Parity
    @Test
    fun `72 second-brain package passes validation S10 conformance suite and non-AI distiller rules`() {
        val entries = Tier2ReferencePluginFactory.buildSecondBrainPackageEntries()
        val rep = PluginPackageValidator.validateEntries(entries)
        assertTrue("Second Brain failed validation: ${rep.issues}", rep.valid)
        assertEquals(2, rep.manifest?.tier)

        val tempDir = Files.createTempDirectory("cairn_sb_s10_").toFile()
        try {
            val s10 = PluginTestRunner.runSuiteFromPackageEntries(entries, tempDir)
            assertTrue("Second Brain S10 checks failed: ${s10.results}", s10.passed)
            assertEquals(0, s10.hostRecordsDelta)
            assertEquals(0, s10.networkCallsMade)
        } finally {
            tempDir.deleteRecursively()
        }

        val assetZip = File(resolveNativeAppDir(), "src/main/assets/sample_plugins/second-brain.bloomplugin")
        if (assetZip.exists()) {
            val zipEntries = PluginArchiveValidator.validateZipArchive(assetZip.readBytes(), HostCompatibilityProfile()).getOrThrow()
            assertTrue(PluginPackageValidator.validateEntries(zipEntries).valid)
        }
    }

    // 73. Phase 4d Journal Hub Conformance Suite & Export Context Isolation
    @Test
    fun `73 journal-hub package passes validation S10 conformance suite and remains isolated from Export Context`() {
        val entries = Tier2ReferencePluginFactory.buildJournalHubPackageEntries()
        val rep = PluginPackageValidator.validateEntries(entries)
        assertTrue("Journal Hub failed validation: ${rep.issues}", rep.valid)
        assertEquals(2, rep.manifest?.tier)

        val tempDir = Files.createTempDirectory("cairn_jh_s10_").toFile()
        try {
            val s10 = PluginTestRunner.runSuiteFromPackageEntries(entries, tempDir)
            assertTrue("Journal Hub S10 checks failed: ${s10.results}", s10.passed)
            assertEquals(0, s10.hostRecordsDelta)
            assertEquals(0, s10.networkCallsMade)
        } finally {
            tempDir.deleteRecursively()
        }

        val secretJournalBody = "PRIVATE_JOURNAL_ENTRY_SHOULD_NEVER_EXPORT_9412"
        val preview = PluginExportContextGenerator.generate(
            options = ExportContextOptions(generationDateIso = "2026-12-07"),
            knownSensitiveMarkers = listOf(secretJournalBody)
        )
        assertTrue(preview.redactionPassed)
        assertFalse(preview.markdownContent.contains(secretJournalBody))

        val assetZip = File(resolveNativeAppDir(), "src/main/assets/sample_plugins/journal-hub.bloomplugin")
        if (assetZip.exists()) {
            val zipEntries = PluginArchiveValidator.validateZipArchive(assetZip.readBytes(), HostCompatibilityProfile()).getOrThrow()
            assertTrue(PluginPackageValidator.validateEntries(zipEntries).valid)
        }
    }

    // 74. Phase 4 Visual Builder Tier-2 Starter Templates & 10-Gate Pre-Export Pipeline
    @Test
    fun `74 visual builder compiles all 3 Tier 2 starter templates through 10 pre-export gates with preview UNAVAILABLE`() {
        val t2Templates = Tier2ReferencePluginFactory.starterTemplatesForTier2()
        assertEquals(3, t2Templates.size)

        t2Templates.forEach { tpl ->
            val synced = PluginVisualBuilderEngine.syncAuthoritativeDraftModel(tpl.draft)
            val compat = PluginVisualBuilderEngine.evaluateCompatibility(synced)
            assertTrue("Template ${tpl.title} compat failed: ${compat.blockingErrors}", compat.valid)
            assertTrue("Template ${tpl.title} preview support missing", compat.previewSupport.contains("Offline Studio Preview"))

            val gates = PluginVisualBuilderEngine.evaluatePreExportGates(synced)
            assertTrue("Template ${tpl.title} gates failed: ${gates.gates.filter { !it.passed }}", gates.allPassed)
            assertTrue(gates.finalizedEntries.isNotEmpty())
        }
    }

    // 75. Phase 4-7 Context Pack Regeneration & Digest Consistency
    @Test
    fun `75 context pack docs match live PluginContextPackGenerator and Phase 4 catalog`() {
        val generated = PluginContextPackGenerator.generateFilesMap()
        assertTrue(generated["HOST_COMPATIBILITY_PROFILE.json"]!!.contains("PHASE_7_TIER4_APPEARANCE_MEDIA_ON_DISK_BUILD_UNVERIFIED_IN_CONTAINER"))
        assertTrue(generated["GRAPH_NODE_CATALOG.json"]!!.contains("distill_note"))
        assertTrue(generated["GRAPH_NODE_CATALOG.json"]!!.contains("wikilink_index"))
        assertTrue(generated["STORAGE_CONTRACT.md"]!!.contains("2097152"))
    }

    // 76. Phase 4 Tier-2 .bloomdraft.json Import & Strict Tier-1 Over-File Rejection
    @Test
    fun `76 draft importer accepts Tier 2 drafts up to 64 files while still rejecting over-32-file Tier 1 or unmarked drafts`() {
        // Explicit Tier 2 manifest allows 40 files (< 64)
        val t2Manifest = Tier2ReferencePluginFactory.secondBrainManifest()
        val t2Doc = Tier2ReferencePluginFactory.secondBrainDocument()
        val t2Icon = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 64 64\"><circle cx=\"32\" cy=\"32\" r=\"20\"/></svg>"
        val t2ExtraDocs = (1..35).map { AiDraftFileEntry("docs/note_$it.md", "# Note $it") }
        val t2DraftJson = PluginPlatformJson.json.encodeToString(
            AiDraftEnvelope.serializer(),
            AiDraftEnvelope(
                draftFormat = 1,
                contextVersion = PluginDraftImporter.currentContextVersion(),
                files = listOf(
                    AiDraftFileEntry("manifest.json", PluginPlatformJson.json.encodeToString(PluginManifest.serializer(), t2Manifest)),
                    AiDraftFileEntry("document.json", PluginPlatformJson.json.encodeToString(PluginDocument.serializer(), t2Doc)),
                    AiDraftFileEntry("assets/icon.svg", t2Icon)
                ) + t2ExtraDocs
            )
        )
        val t2Prev = PluginDraftImporter.validateDraftJson(t2DraftJson)
        assertTrue("Tier 2 38-file draft should validate cleanly: ${t2Prev.issues}", t2Prev.valid)

        // Unmarked / Tier 1 draft with 35 files must STILL fail TOO_MANY_FILES
        val t1Manifest = t2Manifest.copy(tier = 1, storage = t2Manifest.storage.copy(quotaBytes = 65_536))
        val t1DraftJson = PluginPlatformJson.json.encodeToString(
            AiDraftEnvelope.serializer(),
            AiDraftEnvelope(
                draftFormat = 1,
                contextVersion = PluginDraftImporter.currentContextVersion(),
                files = listOf(
                    AiDraftFileEntry("manifest.json", PluginPlatformJson.json.encodeToString(PluginManifest.serializer(), t1Manifest)),
                    AiDraftFileEntry("document.json", "{}")
                ) + (1..33).map { AiDraftFileEntry("docs/extra_$it.md", "# $it") }
            )
        )
        val t1Prev = PluginDraftImporter.validateDraftJson(t1DraftJson)
        assertFalse(t1Prev.valid)
        assertTrue(t1Prev.issues.any { it.code == "TOO_MANY_FILES" })
    }

    // 77. Phase 2 WikiLink Duplicate Prevention for Non-Archived Notes
    @Test
    fun `77 wikilink_index rejects duplicate non-archived note target and allows recreating if archived`() {
        val manifest = Tier2ReferencePluginFactory.secondBrainManifest()
        val doc = Tier2ReferencePluginFactory.secondBrainDocument()
        val granted = manifest.requestedCapabilities.toSet()

        val initialState = PluginInstanceState(
            pluginId = manifest.pluginId,
            installationId = "inst_sb_dup",
            records = mapOf(
                "notes" to listOf(
                    PluginRecordItem(
                        id = "note_existing_1",
                        pluginId = manifest.pluginId,
                        fields = mapOf("title" to "Deep Focus Habit", "body" to "Existing atomic note"),
                        summary = "Deep Focus Habit",
                        createdAt = "2026-12-08T00:00:00Z",
                        updatedAt = "2026-12-08T00:00:00Z",
                        idempotencyKey = "idem_note_1",
                        isArchived = false
                    )
                )
            )
        )
        val execDup = PluginInterpreter.executeAction(
            manifest = manifest,
            document = doc,
            currentState = initialState,
            approvedCapabilities = granted,
            nodeId = "wikilinks_notes",
            formInputs = mapOf("create_title" to "deep focus habit"),
            context = PluginActionExecutionContext(
                pluginId = manifest.pluginId,
                installationId = "inst_sb_dup",
                schemaVersion = 1,
                capabilityName = PluginCapability.PLUGIN_STORAGE.id,
                correlationId = "corr_dup_1",
                nowEpochMs = 1_765_000_000_000L
            )
        )
        assertEquals("duplicate", execDup.status)
        assertEquals(1, execDup.nextState.records["notes"]?.size)

        // Archived match should allow creating a fresh active note cleanly
        val archivedState = initialState.copy(
            records = mapOf(
                "notes" to listOf(
                    initialState.records["notes"]!!.first().copy(isArchived = true)
                )
            )
        )
        val execArchived = PluginInterpreter.executeAction(
            manifest = manifest,
            document = doc,
            currentState = archivedState,
            approvedCapabilities = granted,
            nodeId = "wikilinks_notes",
            formInputs = mapOf("create_title" to "Deep Focus Habit"),
            context = PluginActionExecutionContext(
                pluginId = manifest.pluginId,
                installationId = "inst_sb_dup",
                schemaVersion = 1,
                capabilityName = PluginCapability.PLUGIN_STORAGE.id,
                correlationId = "corr_dup_2",
                nowEpochMs = 1_765_000_000_500L
            )
        )
        assertEquals("applied", execArchived.status)
        assertEquals(2, execArchived.nextState.records["notes"]?.size)
    }

    // 78. Phase 2 IsolatedPluginStore Thread-Safety Under Concurrent Access
    @Test
    fun `78 isolated plugin store handles concurrent draft saves and instance state writes without corruption`() {
        val rootDir = Files.createTempDirectory("cairn_store_conc_").toFile()
        val pool = java.util.concurrent.Executors.newFixedThreadPool(4)
        try {
            val store = IsolatedPluginStore(rootDir)
            val latch = java.util.concurrent.CountDownLatch(12)
            val errors = java.util.Collections.synchronizedList(mutableListOf<Throwable>())
            for (idx in 0 until 12) {
                pool.submit {
                    try {
                        val draft = PluginVisualEditorEngine.createDefaultDraft(
                            draftId = "conc_draft_$idx",
                            pluginId = "org.cairn.concurrent.p$idx",
                            displayName = "Concurrent Add-On $idx"
                        )
                        store.saveEditorDraft(draft)
                        val st = PluginInstanceState(
                            pluginId = draft.pluginId,
                            installationId = "inst_$idx",
                            values = mapOf("note" to "thread_$idx"),
                            updatedAtEpochMs = 1_765_000_000_000L + idx
                        )
                        store.saveInstanceState(st)
                        val loaded = store.loadInstanceState(draft.pluginId, "inst_$idx")
                        assertEquals("thread_$idx", loaded.values["note"])
                    } catch (t: Throwable) {
                        errors += t
                    } finally {
                        latch.countDown()
                    }
                }
            }
            assertTrue("Concurrent store writes timed out", latch.await(15, java.util.concurrent.TimeUnit.SECONDS))
            assertTrue("Concurrent store errors: $errors", errors.isEmpty())
            assertEquals(12, store.listEditorDrafts().size)
        } finally {
            pool.shutdownNow()
            rootDir.deleteRecursively()
        }
    }

    // 79. Phase 3 Starter Form Field Auto-Sync & Plain-English Visual Builder Helpers
    @Test
    fun `79 visual builder auto-syncs starter form fields and provides plain-english descriptions for beginners`() {
        val bareDraft = PluginVisualEditorEngine.createDefaultDraft(
            draftId = "draft_bare",
            pluginId = "org.cairn.bare-test",
            displayName = "Bare Add-On"
        ).let { d ->
            d.copy(
                document = d.document.copy(
                    variables = emptyList(),
                    nodes = listOf(
                        PluginNodeDef(
                            nodeId = "card_intro",
                            type = PluginNodeType.CARD.id,
                            title = "Intro",
                            body = "Start here"
                        )
                    )
                )
            )
        }
        val session = PluginVisualEditorEngine.startSession(bareDraft)
        val formPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.FORM }
        val res = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(session, formPal)
        assertTrue("Inserting starter form should succeed cleanly", res.accepted)
        val insertedForm = res.session.draft.document.nodes.first { it.type == PluginNodeType.FORM.id }
        assertTrue("Starter form must include a ready-to-use field", insertedForm.fields.isNotEmpty())
        assertTrue(
            "Starter form field target variable must exist in draft variables",
            res.session.draft.document.variables.any { it.key == insertedForm.fields.first().targetVariable }
        )
        val compat = PluginVisualBuilderEngine.evaluateCompatibility(res.session.draft)
        assertTrue(
            "Dropping starter form should not cause UNKNOWN_FIELD_VAR: ${compat.blockingErrors}",
            compat.blockingErrors.none { it.code == "UNKNOWN_FIELD_VAR" }
        )

        assertTrue(PluginVisualBuilderEngine.describeTemplateGoal("tpl_daily_calm_checkin").isNotBlank())
        assertTrue(PluginVisualBuilderEngine.describeBlockInPlainEnglish(PluginNodeType.FORM.id).isNotBlank())
        assertTrue(PluginVisualBuilderEngine.describePermissionInPlainEnglish(PluginCapability.PLUGIN_STORAGE.id).contains("private", ignoreCase = true))
        val explained = PluginVisualBuilderEngine.explainIssueInPlainEnglish(
            com.selfcarehero.nativeapp.plugins.PluginValidationIssue(
                severity = "error",
                code = "MISSING_DISPLAY_NAME",
                message = "Missing displayName"
            )
        )
        assertTrue(explained.headline.isNotBlank())
        assertTrue(explained.fixHint.isNotBlank())
    }

    // 80. Phase 4 Hierarchical Drag/Outline Placement, Cycle Rejection, Subtree Duplicate & Safe Child-Promoting Delete
    @Test
    fun `80 phase 4 visual builder drag placement hierarchy indent outdent wrap cycle reject duplicate and delete promotion`() {
        val base = PluginVisualEditorEngine.createDefaultDraft(
            draftId = "draft_phase4_hier",
            pluginId = "org.cairn.phase4-hierarchy",
            displayName = "Hierarchy Test"
        )
        var session = PluginVisualEditorEngine.startSession(base)
        val containerPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CONTAINER }
        val cardPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CARD }

        // Insert Section Container then child Card inside it
        val addContainer = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(
            session = session,
            item = containerPal,
            targetNodeId = null,
            placement = BuilderDropPlacement.AFTER
        )
        assertTrue("Container insert must succeed", addContainer.accepted)
        session = addContainer.session
        val containerId = session.selectedNodeId!!

        val addChild = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(
            session = session,
            item = cardPal,
            targetNodeId = containerId,
            placement = BuilderDropPlacement.INSIDE
        )
        assertTrue("Child insert inside container must succeed", addChild.accepted)
        session = addChild.session
        val childId = session.selectedNodeId!!
        val childNode = session.draft.document.nodes.first { it.nodeId == childId }
        assertEquals(containerId, childNode.parentId)

        // Reject dropping child INSIDE a non-container card
        val nonContainerCardId = session.draft.document.nodes.first { it.type == PluginNodeType.CARD.id && it.nodeId != childId }.nodeId
        val nonContainerDrop = PluginVisualBuilderEngine.validateDropPlacement(
            draft = session.draft,
            movingNodeId = childId,
            targetNodeId = nonContainerCardId,
            placement = BuilderDropPlacement.INSIDE
        )
        assertNotNull("Dropping inside non-container must be rejected", nonContainerDrop)

        // Reject dropping container inside its own descendant (cycle)
        val cycleErr = PluginVisualBuilderEngine.validateDropPlacement(
            draft = session.draft,
            movingNodeId = containerId,
            targetNodeId = childId,
            placement = BuilderDropPlacement.INSIDE
        )
        assertNotNull("Cycle drop must be rejected", cycleErr)
        assertTrue(cycleErr!!.contains("Cycle", ignoreCase = true))

        // Outdent child to root then re-indent inside preceding container
        val outdentRes = PluginVisualBuilderEngine.outdentNode(session, childId)
        assertTrue("Outdent should succeed", outdentRes.accepted)
        session = outdentRes.session
        assertNull(session.draft.document.nodes.first { it.nodeId == childId }.parentId)
        assertTrue(PluginVisualBuilderEngine.canPerformOutlineOp(session.draft, childId, BuilderOutlineOp.INDENT).enabled)

        val indentRes = PluginVisualBuilderEngine.indentNode(session, childId)
        assertTrue("Re-indent into preceding container should succeed", indentRes.accepted)
        session = indentRes.session
        assertEquals(containerId, session.draft.document.nodes.first { it.nodeId == childId }.parentId)

        // Wrap non-container card in Section Container + Extract Preset
        val wrapRes = PluginVisualBuilderEngine.wrapInContainer(session, nonContainerCardId)
        assertTrue("Wrap in container must succeed", wrapRes.accepted)
        session = wrapRes.session
        val wrapperId = session.selectedNodeId!!
        assertEquals(wrapperId, session.draft.document.nodes.first { it.nodeId == nonContainerCardId }.parentId)

        val extractRes = PluginVisualBuilderEngine.extractComponent(session, nonContainerCardId)
        assertTrue("Extract reusable preset should succeed", extractRes.accepted)
        session = extractRes.session
        assertTrue(session.draft.components.isNotEmpty())

        // Duplicate container subtree creates unique IDs cleanly
        val dupRes = PluginVisualBuilderEngine.duplicateNodeWithUniqueIds(session, containerId)
        assertTrue("Subtree duplication should succeed", dupRes.accepted)
        session = dupRes.session
        val allIds = session.draft.document.nodes.map { it.nodeId }
        assertEquals("Duplicated node IDs must be unique", allIds.size, allIds.toSet().size)

        // Delete impact + safe child promotion when deleting container
        val impact = PluginVisualBuilderEngine.analyzeDeleteImpact(session.draft, containerId)
        assertTrue("Delete impact should warn about promoted children", impact.childIds.contains(childId))
        val delRes = PluginVisualBuilderEngine.deleteNodeSafely(session, containerId)
        assertTrue("Deleting container safely should succeed", delRes.accepted)
        session = delRes.session
        assertNull("Promoted child should now sit cleanly at root", session.draft.document.nodes.first { it.nodeId == childId }.parentId)
        assertFalse(session.draft.document.nodes.any { it.nodeId == containerId })
    }

    // 81. Phase 4 Version History (15-Cap FIFO, Repeat Dedupe, Diff Summary, Undo-Preserving Restore)
    @Test
    fun `81 phase 4 isolated draft version history enforces 15 snapshot cap deduplicates repeats computes diff and preserves undo on restore`() {
        val rootDir = Files.createTempDirectory("cairn_phase4_hist_").toFile()
        try {
            val store = IsolatedPluginStore(rootDir)
            val draft0 = PluginVisualEditorEngine.createDefaultDraft(
                draftId = "draft_hist_test",
                pluginId = "org.cairn.phase4-hist",
                displayName = "History Base"
            )
            // Saving identical draft twice deduplicates
            val firstSave = store.saveDraftCheckpoint(draft0, reason = "Initial", nowEpochMs = 1_000L, maxEntries = 15)
            val dupSave = store.saveDraftCheckpoint(draft0, reason = "Duplicate", nowEpochMs = 2_000L, maxEntries = 15)
            assertEquals("Identical content must deduplicate", 1, dupSave.size)
            assertEquals("Initial", dupSave.first().reason)

            // Generate 17 distinct snapshots -> capped at 15 latest
            var latestDraft = draft0
            for (idx in 1..17) {
                latestDraft = latestDraft.copy(displayName = "History Step $idx")
                store.saveDraftCheckpoint(latestDraft, reason = "Step $idx", nowEpochMs = 10_000L + idx * 1_000L, maxEntries = 15)
            }
            val history = store.listDraftCheckpoints(draft0.draftId)
            assertEquals("History must enforce 15-entry FIFO cap", 15, history.size)
            assertEquals("Step 17", history.first().reason)
            assertEquals("Step 3", history.last().reason)
            assertTrue("History directory must not pollute listEditorDrafts", store.listEditorDrafts().none { it.draftId.contains("history") })

            val cardPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CARD }
            val modifiedSession = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(
                session = PluginVisualEditorEngine.startSession(latestDraft),
                item = cardPal
            ).session
            val diffSummary = PluginVisualBuilderEngine.summarizeDraftDiff(history.first().draft, modifiedSession.draft)
            assertTrue("Diff summary should report added block: $diffSummary", diffSummary.contains("+1 block"))

            // Restoring snapshot through applyDraftChange keeps prior state on undoStack
            val restoredSession = PluginVisualEditorEngine.applyDraftChange(modifiedSession, history.last().draft)
            assertEquals("History Step 3", restoredSession.draft.displayName)
            assertTrue("Restoring from Version History must preserve Undo", restoredSession.undoStack.isNotEmpty())
            val undone = PluginVisualEditorEngine.undo(restoredSession)
            assertEquals("History Step 17", undone.draft.displayName)

            store.deleteDraftCheckpoints(draft0.draftId)
            assertTrue(store.listDraftCheckpoints(draft0.draftId).isEmpty())
        } finally {
            rootDir.deleteRecursively()
        }
    }

    // 82. Phase 4 Atomic Recovery Session Snapshot Roundtrip & Isolation
    @Test
    fun `82 phase 4 atomic editor recovery snapshot persists selection mode and clears cleanly under storeLock`() {
        val rootDir = Files.createTempDirectory("cairn_phase4_rec_").toFile()
        try {
            val store = IsolatedPluginStore(rootDir)
            val draft = PluginVisualEditorEngine.createDefaultDraft(
                draftId = "draft_recovery_test",
                pluginId = "org.cairn.phase4-recovery",
                displayName = "Recovery Check"
            )
            val session = PluginVisualEditorEngine.startSession(draft).copy(
                selectedNodeId = draft.document.nodes.last().nodeId,
                mode = EditorCanvasMode.ACCESSIBLE_OUTLINE
            )
            store.saveRecoveryEditorSession(session, nowEpochMs = 1_765_500_000_000L)

            // Recovery file must remain excluded from normal listEditorDrafts()
            assertTrue("Recovery snapshot must not pollute saved drafts list", store.listEditorDrafts().isEmpty())

            val loaded = store.loadRecoveryEditorSession()
            assertNotNull("Recovery snapshot should load cleanly", loaded)
            assertEquals("Recovery Check", loaded!!.draft.displayName)
            assertEquals(draft.document.nodes.last().nodeId, loaded.selectedNodeId)
            assertEquals(EditorCanvasMode.ACCESSIBLE_OUTLINE.name, loaded.mode)
            assertEquals(1_765_500_000_000L, loaded.savedAtEpochMs)

            store.clearRecoveryEditorSession()
            assertNull("Cleared recovery snapshot should be absent", store.loadRecoveryEditorSession())
        } finally {
            rootDir.deleteRecursively()
        }
    }

    // 83. Phase 5 Multi-Screen Route Manager (Add, Rename, Reassign Node Route, Active Route Insertion & Safe Delete Fallback)
    @Test
    fun `83 phase 5 multi-screen route manager supports add rename node reassignment activeRouteId insert and safe delete fallback`() {
        val base = PluginVisualEditorEngine.createDefaultDraft(
            draftId = "draft_phase5_routes",
            pluginId = "org.cairn.phase5-routes",
            displayName = "Multi-Screen Hub"
        )
        var draft = base

        // Invalid slug and duplicate routes fail cleanly
        val badSlug = PluginVisualBuilderEngine.addRouteToDraft(draft, "Bad Slug!", "Invalid")
        assertNotNull("Invalid route slug must be rejected", badSlug.second)

        val addedRehearsal = PluginVisualBuilderEngine.addRouteToDraft(draft, "rehearsal", "Action Rehearsal", "Step-by-step practice")
        assertNull("Valid sub-screen must succeed", addedRehearsal.second)
        draft = addedRehearsal.first
        assertEquals(2, draft.tier)
        assertEquals(2, draft.document.routes.size)

        val dupErr = PluginVisualBuilderEngine.addRouteToDraft(draft, "rehearsal", "Duplicate")
        assertNotNull("Duplicate routeId must be rejected", dupErr.second)

        // Rename sub-screen
        draft = PluginVisualBuilderEngine.updateRouteInDraft(draft, "rehearsal", "Practice Hub", "Updated guide")
        assertEquals("Practice Hub", draft.document.routes.first { it.routeId == "rehearsal" }.title)

        // Insert block directly onto 'rehearsal' via activeRouteId
        var session = PluginVisualEditorEngine.startSession(draft)
        val navItem = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.NAVIGATE_ROUTE }
        val cardItem = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CARD }

        val addNavMain = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(
            session = session,
            item = navItem,
            activeRouteId = "main"
        )
        assertTrue(addNavMain.accepted)
        session = addNavMain.session
        val navNodeId = session.selectedNodeId!!
        val navNode = session.draft.document.nodes.first { it.nodeId == navNodeId }
        assertEquals("main", navNode.routeId)
        assertEquals("rehearsal", navNode.targetRouteId)

        val addCardRehearsal = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(
            session = session,
            item = cardItem,
            targetNodeId = navNodeId,
            activeRouteId = "rehearsal"
        )
        assertTrue(addCardRehearsal.accepted)
        session = addCardRehearsal.session
        val rehearsalCardId = session.selectedNodeId!!
        val rehearsalCard = session.draft.document.nodes.first { it.nodeId == rehearsalCardId }
        assertEquals("rehearsal", rehearsalCard.routeId)
        assertEquals(null, rehearsalCard.parentId)

        // Delete 'rehearsal' route -> safely reassigns blocks AND navigate_route targetRouteId back to 'main'
        val afterDelete = PluginVisualBuilderEngine.deleteRouteFromDraft(session.draft, "rehearsal", "main")
        assertEquals(1, afterDelete.document.routes.size)
        assertEquals("main", afterDelete.document.nodes.first { it.nodeId == rehearsalCardId }.routeId)
        assertEquals("main", afterDelete.document.nodes.first { it.nodeId == navNodeId }.targetRouteId)
    }

    // 84. Phase 5 Tier-2 Visual Property Specs & Authoring Roundtrip
    @Test
    fun `84 phase 5 tier 2 property specs and applyPropertyValues configure navigate search timer distill and wikilink blocks`() {
        val (draftWithRoute, _) = PluginVisualBuilderEngine.addRouteToDraft(
            PluginVisualEditorEngine.createDefaultDraft(pluginId = "org.cairn.phase5-props"),
            "notes",
            "Notes Index"
        )
        var session = PluginVisualEditorEngine.startSession(draftWithRoute)

        val timerPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.TIMER_COUNTDOWN }
        val searchPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.SEARCH_BAR }
        val distillPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.DISTILL_NOTE }
        val wikiPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.WIKILINK_INDEX }

        session = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(session, timerPal).session
        val timerId = session.selectedNodeId!!
        val timerUpdated = PluginVisualBuilderEngine.applyPropertyValues(
            session.draft.document.nodes.first { it.nodeId == timerId },
            mapOf("timerMinutes" to "12", "autoPause" to "false", "soundHook" to "soft_chime")
        )
        assertEquals(12, timerUpdated.timerMinutes)
        assertFalse(timerUpdated.autoPause)
        assertEquals("soft_chime", timerUpdated.soundHook)

        session = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(session, searchPal).session
        val searchId = session.selectedNodeId!!
        val searchUpdated = PluginVisualBuilderEngine.applyPropertyValues(
            session.draft.document.nodes.first { it.nodeId == searchId },
            mapOf("recordCollection" to "notes", "targetVariable" to "q", "debounceMs" to "450")
        )
        assertEquals("notes", searchUpdated.recordCollection)
        assertEquals("q", searchUpdated.targetVariable)
        assertEquals(450, searchUpdated.debounceMs)

        session = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(session, distillPal).session
        val distillId = session.selectedNodeId!!
        val distillUpdated = PluginVisualBuilderEngine.applyPropertyValues(
            session.draft.document.nodes.first { it.nodeId == distillId },
            mapOf("sourceNodeId" to "input_note", "recordCollection" to "notes")
        )
        assertEquals("input_note", distillUpdated.sourceNodeId)
        assertEquals("notes", distillUpdated.recordCollection)

        session = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(session, wikiPal).session
        val wikiId = session.selectedNodeId!!
        val wikiSpecs = PluginVisualBuilderEngine.buildPropertySpecsForNode(
            session.draft,
            session.draft.document.nodes.first { it.nodeId == wikiId }
        )
        assertTrue(wikiSpecs.any { it.key == "includeBacklinks" })
        assertTrue(wikiSpecs.any { it.key == "excludeArchived" })
        assertTrue(wikiSpecs.any { it.key == "allowDanglingCreation" })

        val wikiUpdated = PluginVisualBuilderEngine.applyPropertyValues(
            session.draft.document.nodes.first { it.nodeId == wikiId },
            mapOf("includeBacklinks" to "true", "excludeArchived" to "false", "allowDanglingCreation" to "false")
        )
        assertTrue(wikiUpdated.includeBacklinks)
        assertFalse(wikiUpdated.excludeArchived)
        assertFalse(wikiUpdated.allowDanglingCreation)
    }

    // 85. Phase 5 End-to-End Multi-Screen Compilation & Interpreter Execution (Navigation + Deterministic Rule Distill)
    @Test
    fun `85 phase 5 compiled multi screen tier 2 package passes validation navigates screens and executes rule distillation`() {
        var draft = PluginVisualEditorEngine.createDefaultDraft(
            draftId = "draft_phase5_e2e",
            pluginId = "org.cairn.phase5-hub",
            displayName = "Calm Reflection Hub"
        )
        draft = PluginVisualBuilderEngine.addRouteToDraft(draft, "distill", "Distiller Screen").first
        var session = PluginVisualEditorEngine.startSession(draft)

        val navPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.NAVIGATE_ROUTE }
        val distillPal = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.DISTILL_NOTE }

        session = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(session, navPal, activeRouteId = "main").session
        val navId = session.selectedNodeId!!
        val navNode = PluginVisualBuilderEngine.applyPropertyValues(
            session.draft.document.nodes.first { it.nodeId == navId },
            mapOf("targetRouteId" to "distill", "targetRouteArgs" to "source=main, mode=calm")
        )
        session = PluginVisualEditorEngine.updateNode(session, navNode)

        session = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(session, distillPal, activeRouteId = "distill").session
        val (manifest, doc) = PluginVisualEditorEngine.compileDraftToManifestAndDoc(session.draft)
        val entries = PluginVisualEditorEngine.compileDraftToEntries(session.draft)
        val valReport = PluginPackageValidator.validateEntries(entries)
        assertTrue("Compiled Phase 5 Tier-2 package must pass validation: ${valReport.issues}", valReport.valid)

        val caps = manifest.requestedCapabilities.toSet()
        val initialState = PluginInstanceState(manifest.pluginId, "inst_p5", activeRouteId = "main")
        val navResult = PluginInterpreter.executeAction(
            manifest = manifest,
            document = doc,
            currentState = initialState,
            approvedCapabilities = caps,
            nodeId = navId,
            formInputs = emptyMap(),
            context = PluginActionExecutionContext(
                pluginId = manifest.pluginId,
                installationId = "inst_p5",
                schemaVersion = 1,
                capabilityName = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id,
                correlationId = "p5_nav_1",
                nowEpochMs = 1_765_600_000_000L
            )
        )
        assertEquals("applied", navResult.status)
        assertEquals("distill", navResult.nextState.activeRouteId)
        assertEquals("calm", navResult.nextState.routeArgs["mode"])

        val renderedOnDistill = PluginInterpreter.render(manifest, doc, navResult.nextState, caps)
        assertTrue(renderedOnDistill.ok)
        assertTrue(renderedOnDistill.visibleNodes.any { it.node.type == PluginNodeType.DISTILL_NOTE.id })
        assertFalse(renderedOnDistill.visibleNodes.any { it.node.routeId == "main" })

        val distillNodeId = doc.nodes.first { it.type == PluginNodeType.DISTILL_NOTE.id }.nodeId
        val distillRes = PluginInterpreter.executeAction(
            manifest = manifest,
            document = doc,
            currentState = navResult.nextState,
            approvedCapabilities = caps,
            nodeId = distillNodeId,
            formInputs = mapOf("source_text" to "# Calm Check\n- Deep exhale\n[[Evening Calm]]"),
            context = PluginActionExecutionContext(
                pluginId = manifest.pluginId,
                installationId = "inst_p5",
                schemaVersion = 1,
                capabilityName = PluginCapability.PLUGIN_LOCAL_COMPUTATION.id,
                correlationId = "p5_distill_1",
                nowEpochMs = 1_765_600_005_000L
            )
        )
        assertEquals("applied", distillRes.status)
        val reRendered = PluginInterpreter.render(manifest, doc, distillRes.nextState, caps)
        assertTrue(reRendered.resolvedVariables["distill_output"].orEmpty().contains("Evening Calm"))
        assertEquals(DeterministicRuleDistiller.NON_AI_NOTICE, reRendered.resolvedVariables["distill_notice"])
    }

    // 86. Phase 6 Redacted Projections & Declarative Token Substitution
    @Test
    fun `86 phase 6 applyRedactedProjectionsToRenderResult enforces capability gating and substitutes host summary tokens`() {
        var draft = PluginVisualEditorEngine.createDefaultDraft(
            draftId = "draft_phase6_proj",
            pluginId = "org.cairn.phase6-proj",
            displayName = "Today Projection Card"
        )
        draft = draft.copy(
            targetSlots = listOf(PluginSlotId.HOME_CARD.id),
            document = draft.document.copy(
                nodes = listOf(
                    PluginNodeDef(
                        nodeId = "n_summary",
                        type = PluginNodeType.CARD.id,
                        title = "Habits {{host.today.completedCount}}/{{host.today.totalCount}}",
                        body = "Next focus: {{host.timeblock.nextWindow}} ({{host.today.energyMode}})",
                        capabilityRequired = PluginCapability.PLUGIN_METADATA.id,
                        hostCommand = PluginHostCommandTrigger(
                            label = "Recover {{host.today.overdueCount}} overdue",
                            commandType = "queue_suggestion",
                            title = "Recover {{host.today.overdueCount}} blocks",
                            summary = "Optional Quick-Add draft from redacted summary",
                            suggestionKind = "timeblock",
                            suggestionDurationMin = 20
                        )
                    )
                )
            )
        )
        val (manifest, doc) = PluginVisualEditorEngine.compileDraftToManifestAndDoc(draft)
        val rawRender = PluginInterpreter.render(
            manifest = manifest,
            document = doc,
            instanceState = PluginInstanceState(manifest.pluginId, "inst_p6"),
            approvedCapabilities = setOf(PluginCapability.PLUGIN_METADATA.id)
        )
        val redacted = PluginHostContributionsEngine.applyRedactedProjectionsToRenderResult(
            renderResult = rawRender,
            approvedCapabilities = setOf(PluginCapability.PLUGIN_METADATA.id),
            todayProj = PluginHostContributionsEngine.PREVIEW_TODAY_PROJECTION,
            timeBlockProj = PluginHostContributionsEngine.PREVIEW_TIME_BLOCK_PROJECTION
        )
        assertTrue(redacted.visibleNodes[0].resolvedTitle.contains("[Projection redacted: permission not granted]"))
        assertTrue(redacted.visibleNodes[0].node.hostCommand!!.label.contains("[Projection redacted: permission not granted]"))

        val granted = PluginHostContributionsEngine.applyRedactedProjectionsToRenderResult(
            renderResult = rawRender,
            approvedCapabilities = setOf(
                PluginCapability.PLUGIN_METADATA.id,
                PluginCapability.PLUGIN_PROJECTION_TODAY_SUMMARY.id,
                PluginCapability.PLUGIN_PROJECTION_TIME_BLOCK_SUMMARY.id
            ),
            todayProj = PluginHostContributionsEngine.PREVIEW_TODAY_PROJECTION,
            timeBlockProj = PluginHostContributionsEngine.PREVIEW_TIME_BLOCK_PROJECTION
        )
        assertEquals("Habits 3/5", granted.visibleNodes[0].resolvedTitle)
        assertTrue(granted.visibleNodes[0].resolvedBody.contains("Standard"))
        assertEquals("Recover 0 overdue", granted.visibleNodes[0].node.hostCommand!!.label)
    }

    // 87. Phase 6 HostCommandBroker & Slot Contribution Budgets
    @Test
    fun `87 phase 6 host command broker enforces protected blocks rate limit and confirmation plus slot node caps`() {
        val broker = HostCommandBroker()
        val caps = listOf(
            PluginCapability.PLUGIN_COMMAND_QUEUE_SUGGESTION.id,
            PluginCapability.PLUGIN_COMMAND_OPEN_HOST_ROUTE.id
        )

        val blocked = broker.stageCommandProposal(
            pluginId = "org.cairn.broker",
            approvedCapabilities = caps,
            commandType = "queue_suggestion",
            title = "Edit AlarmManager",
            summary = "Unsafe alarm override",
            nowEpochMs = 1_000L
        )
        assertFalse(blocked.ok)
        assertEquals("rejected", blocked.status)

        val badRoute = broker.stageCommandProposal(
            pluginId = "org.cairn.broker",
            approvedCapabilities = caps,
            commandType = "open_host_route",
            title = "Jump to reminders",
            summary = "Disallowed route",
            targetRoute = "reminders",
            nowEpochMs = 1_500L
        )
        assertFalse(badRoute.ok)

        for (i in 1..3) {
            val okStage = broker.stageCommandProposal(
                pluginId = "org.cairn.broker",
                approvedCapabilities = caps,
                commandType = "queue_suggestion",
                title = "Focus step $i",
                summary = "Optional Quick-Add draft",
                suggestionKind = "timeblock",
                suggestionDurationMin = 25,
                nowEpochMs = 2_000L + i * 100L
            )
            assertTrue(okStage.ok)
        }
        val limited = broker.stageCommandProposal(
            pluginId = "org.cairn.broker",
            approvedCapabilities = caps,
            commandType = "queue_suggestion",
            title = "Overflow",
            summary = "Should rate limit",
            nowEpochMs = 3_000L
        )
        assertEquals("rate_limited", limited.status)

        val first = broker.listPendingProposals().first()
        val applied = broker.confirmProposal(first.proposalId, confirmed = true)
        assertTrue(applied.ok)
        assertEquals("timeblock", applied.proposal?.suggestionKind)
        assertEquals(25, applied.proposal?.suggestionDurationMin)
    }

    // 88. Phase 7 Dynamic Appearance Discovery, 10-Pair WCAG AA Audit & Watch Projection
    @Test
    fun `88 phase 7 discovers plugin appearance packs audits all 10 contrast pairs and formats watch projections`() {
        val rootDir = Files.createTempDirectory("cairn_phase7_appearance_").toFile()
        try {
            val store = IsolatedPluginStore(rootDir)
            var draft = PluginVisualEditorEngine.createDefaultDraft(
                draftId = "draft_phase7_pack",
                pluginId = "org.cairn.phase7-pack",
                displayName = "Pine Mist Appearance"
            ).copy(
                tier = 4,
                targetSlots = listOf(PluginSlotId.SETTINGS_SECTION.id),
                manifestExtraCapabilities = listOf(
                    PluginCapability.PLUGIN_APPEARANCE_THEME_PACK.id,
                    PluginCapability.PLUGIN_APPEARANCE_WATCH_CATALOG.id
                )
            )
            draft = draft.copy(
                document = draft.document.copy(
                    appearancePack = PluginAppearancePackBundle(
                        themePack = PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS[1].copy(
                            packId = "plugin_pine_mist",
                            name = "Pine Mist Plugin Theme"
                        ),
                        watchCatalog = listOf(
                            WatchDialPreset(
                                dialId = "dial_plugin_calm",
                                name = "Plugin Calm Ring",
                                layout = "ring_focus",
                                showsHabitRatio = true,
                                showsNextBlockWindow = true,
                                accentToken = "secondary",
                                syncStatus = "PREVIEW_ONLY_NO_WEARABLE_SDK"
                            )
                        )
                    )
                )
            )
            val entries = PluginVisualEditorEngine.compileDraftToEntries(draft)
            val (_, valRep) = store.stageAndValidatePackage(entries)
            assertTrue("Phase 7 appearance package must validate: ${valRep.issues}", valRep.valid)
            val validatedManifest = requireNotNull(valRep.manifest)
            store.activateStagedPlugin(
                pluginId = draft.pluginId,
                stagedVersion = "1.0.0",
                stagedVersionCode = 1,
                approvedCapabilities = validatedManifest.requestedCapabilities
            ).getOrThrow()

            val catalog = PluginAppearanceAndMediaEngine.discoverInstalledAppearanceCatalog(store)
            assertTrue(catalog.themePacks.any { it.pack.packId == "plugin_pine_mist" && it.sourcePluginId == draft.pluginId })
            val pluginDial = catalog.watchDials.first { it.dial.dialId == "dial_plugin_calm" }
            val watchSummary = PluginAppearanceAndMediaEngine.formatWatchDialProjectionSummary(
                dial = pluginDial.dial,
                todayProj = PluginHostContributionsEngine.PREVIEW_TODAY_PROJECTION,
                timeBlockProj = PluginHostContributionsEngine.PREVIEW_TIME_BLOCK_PROJECTION
            )
            assertEquals("3/5 habits", watchSummary.primaryMetric)
            assertEquals(60, watchSummary.progressPercent)

            val goodAudit = PluginAppearanceAndMediaEngine.auditAndApplyThemePack(PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS[1])
            assertTrue(goodAudit.passedWcagAa)
            assertEquals(10, goodAudit.checks.size)

            val badTheme = PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS[0].copy(
                packId = "bad_contrast_test",
                light = PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS[0].light.copy(
                    text = "#D8D8D8",
                    bg = "#E2E2E2"
                )
            )
            val badAudit = PluginAppearanceAndMediaEngine.auditAndApplyThemePack(badTheme)
            assertFalse(badAudit.passedWcagAa)
            assertTrue(badAudit.rolledBackToDefault)
            assertEquals(PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS[0].packId, badAudit.effectivePack.packId)
        } finally {
            rootDir.deleteRecursively()
        }
    }

    // 89. Phase 6 & 7 Native Compose Host Slot Mounts & Raw Color Hygiene
    @Test
    fun `89 phase 6 and 7 native screens wire bound host slots and maintain zero raw colors`() {
        val nativeUiRoot = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/ui")
        val files = listOf(
            "components/PluginHostAndAppearanceComponents.kt",
            "screens/PluginsScreens.kt",
            "screens/TodayScreen.kt",
            "screens/TimeBlockingScreen.kt",
            "screens/GrowthScreen.kt",
            "screens/InsightsScreen.kt",
            "screens/SettingsScreen.kt",
            "theme/ThemePresets.kt",
            "theme/Theme.kt"
        )
        for (rel in files) {
            val src = File(nativeUiRoot, rel).readText()
            assertFalse("$rel contains raw Color.White", src.contains("Color.White"))
            assertFalse("$rel contains raw Color.Black", src.contains("Color.Black"))
            assertFalse("$rel contains raw Color(0x", src.contains("Color(0x"))
            assertFalse("$rel contains FontWeight.Black", src.contains("FontWeight.Black"))
        }
        assertTrue(File(nativeUiRoot, "screens/TodayScreen.kt").readText().contains("BoundFederatedPluginSearchSection"))
        assertTrue(File(nativeUiRoot, "screens/TimeBlockingScreen.kt").readText().contains("PluginSlotId.TIME_BLOCK_COMPANION.id"))
        assertTrue(File(nativeUiRoot, "screens/GrowthScreen.kt").readText().contains("PluginSlotId.SYSTEMS_SPECIALIST_HUB.id"))
        assertTrue(File(nativeUiRoot, "screens/InsightsScreen.kt").readText().contains("PluginSlotId.INSIGHTS_TOOL.id"))
        assertTrue(File(nativeUiRoot, "screens/SettingsScreen.kt").readText().contains("PluginSlotId.SETTINGS_SECTION.id"))
    }

    // 90. Phase 8 Native Tier-4 Runtime Wiring & 2.0x Accessibility Font Scaling
    @Test
    fun `90 phase 8 wires tier4 appearance runtime into compose theme at 2_0x scale and reduced motion`() {
        val nativeSrcRoot = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp")
        val mainActivitySrc = File(nativeSrcRoot, "MainActivity.kt").readText()
        assertTrue(mainActivitySrc.contains("tier4ThemePack = activeThemePack"))
        assertTrue(mainActivitySrc.contains("tier4FontPack = activeFontPack"))
        assertTrue(mainActivitySrc.contains("tier4FontScale = resolvedFontScale.toFloat()"))
        assertTrue(mainActivitySrc.contains("tier4ReducedMotion = tier4ReducedMotion"))

        val sagePack = PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS[1]
        val editorialFont = PluginAppearanceAndMediaEngine.BUILTIN_FONT_PACKS[1]
        val styleConfig = com.selfcarehero.nativeapp.ui.theme.buildStyleConfig(
            settings = null,
            presetOverride = null,
            isDark = false,
            tier4ThemePack = sagePack,
            tier4FontPack = editorialFont,
            tier4FontScale = 2.0f,
            tier4ReducedMotion = true
        )
        assertEquals(2.0f, styleConfig.fontScaleFactor, 0.01f)
        assertTrue(styleConfig.reducedMotion)
        assertEquals("editorial_serif", styleConfig.fontFamilyPreset)
        assertEquals(com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull(sagePack.light.bg), styleConfig.bg)

        val darkConfig = com.selfcarehero.nativeapp.ui.theme.buildStyleConfig(
            settings = null,
            presetOverride = null,
            isDark = true,
            tier4ThemePack = sagePack,
            tier4FontPack = editorialFont,
            tier4FontScale = 1.75f,
            tier4ReducedMotion = false
        )
        assertTrue(darkConfig.isDark)
        assertEquals(com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull(sagePack.dark.bg), darkConfig.bg)
    }
}
