package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.plugins.PluginPlacementOption
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceCapability
import com.selfcarehero.nativeapp.plugins.PluginWorkspacePermissionBroker
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Json
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Store
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Validator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PluginPlatformV2AndWorkflowTest {

    private fun tempFilesDir(): File =
        Files.createTempDirectory("cairn_plugin_v2_test_").toFile()

    @Test
    fun connectedStudyWorkspace_executesConditionalBranchAggregationsAndSearch() {
        val pkg = PluginWorkspaceV2Templates.connectedStudyWorkspace()
        val report = PluginWorkspaceV2Validator.validate(pkg)
        assertTrue("Template must validate cleanly: ${report.issues}", report.valid)
        assertTrue(pkg.screens.size >= 4)
        assertTrue(pkg.collections.isNotEmpty())

        val initialState = PluginWorkspaceV2Runtime.buildInitialState(pkg)
        val logWorkflow = pkg.workflows.first { it.id == "wf_save_study_session" }

        // 1. Form validation rejects missing required field
        val schema = pkg.collections.first { it.id == "study_sessions" }
        val invalidErrs = PluginWorkspaceV2Runtime.validateRecordInputs(schema, mapOf("minutes" to "50"))
        assertTrue("Missing required topic must fail validation", invalidErrs.isNotEmpty())

        // 2. Submit a 60-minute deep focus session -> triggers >=45m conditional branch & Cairn action proposal
        val res1 = PluginWorkspaceV2Runtime.executeWorkflow(
            pkg = pkg,
            workflow = logWorkflow,
            state = initialState,
            grantedCapabilities = setOf(
                PluginWorkspaceCapability.PLUGIN_STORAGE.id,
                PluginWorkspaceCapability.CAIRN_WRITE_LEARNING.id
            ),
            inputs = mapOf(
                "topic" to "Distributed Systems Consensus",
                "minutes" to "60",
                "subject" to "Systems",
                "confidence" to "4",
                "takeaway" to "Reviewed Raft leader election"
            ),
            nowEpochMs = 1_700_000_000_000L
        )
        assertTrue(res1.ok)
        assertEquals("60", res1.nextState.variables["total_study_min"])
        assertEquals("1", res1.nextState.variables["session_count"])
        assertEquals("20", res1.nextState.variables["study_percent"]) // 60 / 300 = 20%
        assertEquals(1, res1.pendingHostActions.size)
        assertEquals("add_learning", res1.pendingHostActions.first().actionType)

        // 3. Submit a 25-minute quick recall session -> takes else branch (no deep-focus Cairn action)
        val res2 = PluginWorkspaceV2Runtime.executeWorkflow(
            pkg = pkg,
            workflow = logWorkflow,
            state = res1.nextState,
            grantedCapabilities = setOf(
                PluginWorkspaceCapability.PLUGIN_STORAGE.id,
                PluginWorkspaceCapability.CAIRN_WRITE_LEARNING.id
            ),
            inputs = mapOf(
                "topic" to "Flashcard Review",
                "minutes" to "25",
                "subject" to "Core Skill",
                "confidence" to "5"
            ),
            nowEpochMs = 1_700_086_400_000L // +1 day
        )
        assertTrue(res2.ok)
        assertEquals("85", res2.nextState.variables["total_study_min"])
        assertEquals("2", res2.nextState.variables["session_count"])
        assertEquals(0, res2.pendingHostActions.size)

        // 4. Search & filter records cleanly
        val filtered = PluginWorkspaceV2Runtime.queryRecords(
            state = res2.nextState,
            schema = schema,
            searchQuery = "raft",
            filters = mapOf("subject" to "Systems")
        )
        assertEquals(1, filtered.size)
        assertEquals("Distributed Systems Consensus", filtered.first().fields["topic"])
    }

    @Test
    fun permissionsAreDenyByDefault_hardDenyPrivateData_andLiveRevocationBlocksReadsAndWrites() {
        val syntheticState = AppState(
            connectedGoals = listOf(ConnectedGoal(id = "g1", title = "Learn Rust", priority = "high")),
            nodes = listOf(NodeItem(id = "h1", n = "Morning Walk")),
            jr = listOf(JournalEntry(id = "j1", d = "2026-12-16", m = 4, t = "TOP SECRET PRIVATE JOURNAL"))
        )

        // Default plugin.storage only -> zero Cairn data visible
        val deniedSnap = PluginWorkspacePermissionBroker.buildScopedCairnSnapshot(
            appState = syntheticState,
            grantedCapabilities = setOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id)
        )
        assertTrue(deniedSnap.goals.isEmpty())
        assertTrue(deniedSnap.habitsAndRoutines.isEmpty())

        // Grant only goals read -> goals visible, habits still hidden, private journals never exposed anywhere
        val goalsOnlySnap = PluginWorkspacePermissionBroker.buildScopedCairnSnapshot(
            appState = syntheticState,
            grantedCapabilities = setOf(
                PluginWorkspaceCapability.PLUGIN_STORAGE.id,
                PluginWorkspaceCapability.CAIRN_READ_GOALS.id
            )
        )
        assertEquals(1, goalsOnlySnap.goals.size)
        assertEquals("Learn Rust", goalsOnlySnap.goals.first().title)
        assertTrue(goalsOnlySnap.habitsAndRoutines.isEmpty())

        // Hard-denied capabilities are permanently blocked even if requested
        val hardDenied = listOf(
            "cairn.read.journal_private",
            "pin.read",
            "alarm.bypass",
            "network.http",
            "code.exec",
            "webview.eval",
            "host.write.state"
        )
        hardDenied.forEach { cap ->
            assertTrue("$cap must be hard-denied", PluginWorkspacePermissionBroker.isHardDenied(cap))
            val (allowed, _) = PluginWorkspacePermissionBroker.isAuthorized(setOf(cap), cap)
            assertFalse("$cap must never authorize", allowed)
        }

        // Revoking cairn.write.learning gracefully blocks workflow host action without crashing
        val pkg = PluginWorkspaceV2Templates.connectedStudyWorkspace()
        val res = PluginWorkspaceV2Runtime.executeWorkflow(
            pkg = pkg,
            workflow = pkg.workflows.first { it.id == "wf_save_study_session" },
            state = PluginWorkspaceV2Runtime.buildInitialState(pkg),
            grantedCapabilities = setOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id),
            inputs = mapOf("topic" to "Algorithms", "minutes" to "50", "subject" to "Systems", "confidence" to "4")
        )
        assertTrue(res.ok)
        assertTrue(res.pendingHostActions.isEmpty())
        assertTrue(res.blockedPermissionNotices.isNotEmpty())
    }

    @Test
    fun validatorRejectsExecutableCodeScriptsWebViewAndMalformedImports() {
        val base = PluginWorkspaceV2Templates.blankWorkspace()
        val scriptInjected = base.copy(description = "Helpful tool <script>alert(1)</script>")
        val report1 = PluginWorkspaceV2Validator.validate(scriptInjected)
        assertFalse(report1.valid)

        val jsInjected = base.copy(name = "javascript:eval(document.cookie)")
        val report2 = PluginWorkspaceV2Validator.validate(jsInjected)
        assertFalse(report2.valid)

        val store = PluginWorkspaceV2Store(tempFilesDir())
        assertTrue(store.parseAndValidateImportJson("{not valid json").isFailure)

        // Tampered SHA-256 must fail import validation
        val validReport = PluginWorkspaceV2Validator.validate(base)
        val tampered = base.copy(packageSha256 = "0000000000000000000000000000000000000000000000000000000000000000")
        val tamperedJson = PluginWorkspaceV2Json.json.encodeToString(PluginWorkspaceV2Package.serializer(), tampered)
        assertTrue(store.parseAndValidateImportJson(tamperedJson).isFailure)
        assertTrue(validReport.packageSha256.length == 64)
    }

    @Test
    fun storeSupportsRestartPersistence_updatePermissionDiff_rollback_andUninstallRetentionChoices() {
        val dir = tempFilesDir()
        val store1 = PluginWorkspaceV2Store(dir)
        val v1 = PluginWorkspaceV2Templates.connectedStudyWorkspace()

        // Install v1 with minimal capabilities
        val inst1 = store1.installOrUpdate(
            pkg = v1,
            approvedCapabilities = listOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id, PluginWorkspaceCapability.CAIRN_READ_GOALS.id),
            selectedPlacements = listOf(PluginPlacementOption.DEDICATED_SCREEN.id, PluginPlacementOption.TODAY_CARD.id, PluginPlacementOption.DEEP_LINK.id)
        ).getOrThrow()
        assertEquals("1.0.0", inst1.version)
        assertFalse(inst1.hasRollbackSnapshot)

        // Persist a record in v1
        val savedState = PluginWorkspaceV2Runtime.executeWorkflow(
            pkg = v1,
            workflow = v1.workflows.first { it.id == "wf_save_study_session" },
            state = store1.loadState(v1.pluginId, v1),
            grantedCapabilities = inst1.grantedCapabilities.toSet(),
            inputs = mapOf("topic" to "Compiler Design", "minutes" to "30", "subject" to "Systems", "confidence" to "4")
        ).nextState
        store1.saveState(savedState)

        // Simulate app restart with fresh store instance
        val store2 = PluginWorkspaceV2Store(dir)
        val reloadedPkg = store2.loadInstalledPackage(v1.pluginId)
        assertNotNull(reloadedPkg)
        val reloadedState = store2.loadState(v1.pluginId, reloadedPkg!!)
        assertEquals(1, reloadedState.recordsByCollection["study_sessions"].orEmpty().size)

        // Compute permission diff for v2 update requesting additional write capability
        val v2 = v1.copy(
            version = "2.0.0",
            versionCode = 2,
            requestedCapabilities = v1.requestedCapabilities + PluginWorkspaceCapability.CAIRN_WRITE_TASKS_TIMEBLOCKS.id
        )
        val currentRec = store2.loadRegistrySafe().plugins.first { it.pluginId == v1.pluginId }
        val diff = PluginWorkspacePermissionBroker.computePermissionDiff(currentRec, v2)
        assertTrue(diff.isUpdate)
        assertTrue(PluginWorkspaceCapability.CAIRN_WRITE_TASKS_TIMEBLOCKS.id in diff.addedCapabilities)

        // Apply update -> rollback snapshot created
        val inst2 = store2.installOrUpdate(
            pkg = v2,
            approvedCapabilities = v2.requestedCapabilities,
            selectedPlacements = currentRec.activePlacements
        ).getOrThrow()
        assertEquals("2.0.0", inst2.version)
        assertTrue(inst2.hasRollbackSnapshot)

        // Rollback restores v1 cleanly
        val rolledBack = store2.rollbackToPrevious(v1.pluginId).getOrThrow()
        assertEquals("1.0.0", rolledBack.version)
        assertFalse(rolledBack.hasRollbackSnapshot)

        // Deep link parsing
        assertEquals(v1.pluginId to "log", PluginWorkspaceV2Runtime.parseDeepLink("plugin://${v1.pluginId}/log"))
        assertNull(PluginWorkspaceV2Runtime.parseDeepLink("https://evil.example/plugin"))

        // Uninstall keeping data -> appears in orphaned data list
        assertTrue(store2.uninstall(v1.pluginId, keepData = true))
        val orphans = store2.listOrphanedData()
        assertEquals(1, orphans.size)
        assertEquals(1, orphans.first().recordCount)
        assertTrue(store2.deleteOrphanedData(v1.pluginId))
        assertTrue(store2.listOrphanedData().isEmpty())

        // Reinstall & uninstall with keepData = false wipes everything
        store2.installOrUpdate(v1, listOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id), listOf(PluginPlacementOption.DEDICATED_SCREEN.id)).getOrThrow()
        assertTrue(store2.uninstall(v1.pluginId, keepData = false))
        assertTrue(store2.listOrphanedData().isEmpty())
    }
}
