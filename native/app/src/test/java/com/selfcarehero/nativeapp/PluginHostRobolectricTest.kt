package com.selfcarehero.nativeapp

import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.IsolatedPluginStore
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginContextPackGenerator
import com.selfcarehero.nativeapp.plugins.PluginImporter
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.plugins.Tier2ReferencePluginFactory
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PluginHostRobolectricTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun appContext(): SelfCareHeroApp = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        CairnTestFixtures.resetRobolectricAppStorage(appContext())
    }

    @After
    fun tearDown() {
        CairnTestFixtures.resetRobolectricAppStorage(appContext())
    }

    // 18. Process recreation test via Robolectric SanctuaryViewModel + SavedStateHandle + disk store
    @Test
    fun `18 process recreation restores selected plugin, registry, and committed records across ViewModel instances`() {
        val app = appContext()
        val store = IsolatedPluginStore(app.filesDir)
        val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val (_, rep) = store.stageAndValidatePackage(entries, nowEpochMs = 1_765_000_000_000L)
        assertTrue(rep.valid)

        val caps = listOf(
            PluginCapability.PLUGIN_METADATA.id,
            PluginCapability.PLUGIN_STORAGE.id,
            PluginCapability.PLUGIN_THEME_TOKENS.id,
            PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
        )
        val activated = store.activateStagedPlugin(
            pluginId = "org.cairn.daily-calm-checkin",
            stagedVersion = "1.0.0",
            stagedVersionCode = 1,
            approvedCapabilities = caps,
            enableImmediately = true,
            nowEpochMs = 1_765_000_000_000L
        ).getOrThrow()

        // Run first ViewModel instance and write a record via ViewModel
        val savedHandle1 = SavedStateHandle()
        val vm1 = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, savedHandle1))
        vm1.openPluginRunner(activated.pluginId)
        vm1.executePluginNodeAction(
            pluginId = activated.pluginId,
            nodeId = "form_checkin",
            formInputs = mapOf("state" to "calm", "note" to "Survived process death"),
            confirmed = true,
            cancelled = false
        )

        AsyncTestAwait.awaitCondition(timeoutMs = 10_000L, description = "plugin checkin record flush") {
            (store.loadInstanceState(activated.pluginId, activated.installationId)
                .records["checkins"]?.size ?: 0) >= 1
        }
        val savedCount = store.loadInstanceState(activated.pluginId, activated.installationId)
            .records["checkins"]?.size ?: 0
        assertEquals(1, savedCount)

        // Simulate OS process death: construct fresh SavedStateHandle preserving saved keys + new SanctuaryViewModel
        val restoredHandle = SavedStateHandle(mapOf("selectedPluginId" to savedHandle1.get<String>("selectedPluginId")))
        CairnTestFixtures.clearTrackedViewModels()
        val vm2 = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, restoredHandle))
        AsyncTestAwait.awaitCondition(timeoutMs = 10_000L, description = "vm2 activePluginRender hydration") {
            vm2.activePluginRender.value != null &&
                !vm2.activePluginRender.value?.recordCollections?.get("checkins").isNullOrEmpty()
        }

        assertEquals(activated.pluginId, vm2.selectedPluginId.value)
        assertTrue(vm2.todayPluginSlotItems.value.isEmpty())
        val rendered = vm2.activePluginRender.value
        assertNotNull(rendered)
        assertTrue(rendered!!.ok)
        val restoredRecords = rendered.recordCollections["checkins"].orEmpty()
        assertEquals(1, restoredRecords.size)
        assertEquals("Survived process death", restoredRecords.first().fields["note"])
    }

    // 25. Host remains usable after plugin failure
    @Test
    fun `25 host workspace and ViewModel remain responsive and intact after malformed or quarantined plugin failure`() {
        val app = appContext()
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))

        // Attempt importing a corrupted ZIP byte payload
        val corruptZip = "NOT_A_VALID_ZIP_ARCHIVE".toByteArray()
        val (badRec, badRep) = PluginImporter.importZipIntoStore(vm.pluginStore, corruptZip, vm.hostCompatibilityProfile)
        assertEquals(null, badRec)
        assertFalse(badRep.valid)

        // Install a valid plugin, then tamper its files on disk to trigger quarantine
        val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val (_, validRep) = vm.pluginStore.stageAndValidatePackage(entries)
        assertTrue(validRep.valid)
        val activated = vm.pluginStore.activateStagedPlugin(
            pluginId = "org.cairn.daily-calm-checkin",
            stagedVersion = "1.0.0",
            stagedVersionCode = 1,
            approvedCapabilities = validRep.manifest!!.requestedCapabilities
        ).getOrThrow()
        File(
            app.filesDir,
            "cairn_plugins_v1/packages/${activated.pluginId}/${activated.activeVersion}_${activated.activeVersionCode}/document.json"
        ).writeText("{corrupt_tamper")

        // Trigger quarantined action via ViewModel — must NOT throw or crash host
        vm.openPluginRunner(activated.pluginId)
        vm.executePluginNodeAction(
            pluginId = activated.pluginId,
            nodeId = "form_checkin",
            formInputs = mapOf("state" to "calm", "note" to "Should quarantine cleanly")
        )
        AsyncTestAwait.awaitCondition(timeoutMs = 10_000L, description = "tampered plugin transition to QUARANTINED") {
            vm.pluginRegistry.value.firstOrNull { it.pluginId == activated.pluginId }?.lifecycleState ==
                PluginLifecycleState.QUARANTINED.id
        }
        assertEquals(
            PluginLifecycleState.QUARANTINED.id,
            vm.pluginRegistry.value.firstOrNull { it.pluginId == activated.pluginId }?.lifecycleState
        )

        // Verify host ViewModel core operations still succeed without interference
        vm.showToast("Host healthy")
        assertEquals("Host healthy", vm.toastMessage.value)
        assertNotNull(vm.appState.value)
        vm.startNewEditorDraft()
        assertTrue(vm.pluginEditorSession.value.draft.pluginId.startsWith("org.cairn.custom.addon."))
    }

    // 64. Phase 3c Visual Builder process-death recovery (SavedStateHandle + disk) of valid & invalid local drafts and export gate safety
    @Test
    fun `64 process recreation recovers both valid and incomplete local studio drafts via SavedStateHandle and disk while blocking invalid export`() {
        val app = appContext()
        val handle1 = SavedStateHandle()
        val vm1 = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, handle1))

        // Create an edited, temporarily invalid draft (touch target < 48dp + ACCESSIBLE_OUTLINE mode)
        vm1.startNewEditorDraft()
        val initialPluginId = vm1.pluginEditorSession.value.draft.pluginId
        vm1.setEditorCanvasMode(EditorCanvasMode.ACCESSIBLE_OUTLINE)
        val containerItem = PluginVisualEditorEngine.paletteItems.first { it.nodeType == PluginNodeType.CONTAINER }
        vm1.addEditorPaletteItem(containerItem)
        val addedNodeId = vm1.pluginEditorSession.value.selectedNodeId!!
        vm1.applyEditorPropertyValues(
            nodeId = addedNodeId,
            values = mapOf(
                "title" to "Recovered Studio Container",
                "minTouchTargetDp" to "36"
            )
        )
        assertFalse("Incomplete <48dp draft must report blocking error live", vm1.editorCompatibilityReport.value.valid)

        AsyncTestAwait.awaitCondition(timeoutMs = 10_000L, description = "editor recovery snapshot disk flush") {
            vm1.pluginStore.loadRecoveryEditorSession()?.draft?.pluginId == initialPluginId
        }
        assertNotNull(vm1.pluginStore.loadRecoveryEditorSession())

        // Pre-export 10-gate check must block invalid export without producing output entries
        val gateRep = vm1.evaluateEditorPreExportGates()
        assertFalse(gateRep.allPassed)
        assertTrue(gateRep.finalizedEntries.isEmpty())

        // 1. Simulate OS process recreation preserving SavedStateHandle keys (invalid local draft stays preserved for repair!)
        val restoredHandle = SavedStateHandle(
            mapOf(
                "editorDraftJson" to handle1.get<String>("editorDraftJson"),
                "editorSelectedNodeId" to handle1.get<String>("editorSelectedNodeId"),
                "editorMode" to handle1.get<String>("editorMode")
            )
        )
        CairnTestFixtures.clearTrackedViewModels()
        val vm2 = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, restoredHandle))
        assertEquals(initialPluginId, vm2.pluginEditorSession.value.draft.pluginId)
        assertEquals(EditorCanvasMode.ACCESSIBLE_OUTLINE, vm2.pluginEditorSession.value.mode)
        assertEquals(addedNodeId, vm2.pluginEditorSession.value.selectedNodeId)
        val recoveredNode = vm2.pluginEditorSession.value.draft.document.nodes.first { it.nodeId == addedNodeId }
        assertEquals("Recovered Studio Container", recoveredNode.title)
        assertEquals(36, recoveredNode.minTouchTargetDp)
        assertFalse(vm2.editorCompatibilityReport.value.valid)

        // 2. Repair touch target cleanly and confirm disk recovery on a fresh empty SavedStateHandle also works
        vm2.applyEditorPropertyValues(addedNodeId, mapOf("minTouchTargetDp" to "48"))
        AsyncTestAwait.awaitCondition(timeoutMs = 10_000L, description = "repaired editor recovery flush") {
            val snap = vm2.pluginStore.loadRecoveryEditorSession()
            snap?.draft?.document?.nodes?.firstOrNull { it.nodeId == addedNodeId }?.minTouchTargetDp == 48
        }

        CairnTestFixtures.clearTrackedViewModels()
        val vm3 = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        AsyncTestAwait.awaitCondition(timeoutMs = 10_000L, description = "vm3 disk editor session restore") {
            vm3.pluginEditorSession.value.draft.pluginId == initialPluginId
        }
        assertEquals(initialPluginId, vm3.pluginEditorSession.value.draft.pluginId)
        assertEquals(EditorCanvasMode.ACCESSIBLE_OUTLINE, vm3.pluginEditorSession.value.mode)
        assertTrue(vm3.evaluateEditorPreExportGates().allPassed)
    }

    // 77. Phase 4 Tier-2 Process-Death Survival of Route Navigation Stack, Tags, Favorites, Drafts & [[WikiLinks]]
    @Test
    fun `77 process recreation preserves Tier 2 activeRouteId routeStack tags favorites drafts and wikilinked notes`() {
        val app = appContext()
        val store = IsolatedPluginStore(app.filesDir)
        val entries = Tier2ReferencePluginFactory.buildSecondBrainPackageEntries()
        val (_, rep) = store.stageAndValidatePackage(entries, nowEpochMs = 1_765_000_000_000L)
        assertTrue("Second Brain staging failed: ${rep.issues}", rep.valid)

        val caps = rep.manifest!!.requestedCapabilities
        val activated = store.activateStagedPlugin(
            pluginId = "org.cairn.second-brain",
            stagedVersion = "1.0.0",
            stagedVersionCode = 1,
            approvedCapabilities = caps,
            enableImmediately = true,
            nowEpochMs = 1_765_000_001_000L
        ).getOrThrow()

        val handle1 = SavedStateHandle()
        val vm1 = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, handle1))
        vm1.openPluginRunner(activated.pluginId)
        vm1.navigatePluginRoute(activated.pluginId, "notes")
        vm1.executePluginNodeAction(
            pluginId = activated.pluginId,
            nodeId = "form_atomic_note",
            formInputs = mapOf(
                "title" to "Evergreen Note",
                "para_category" to "Resource",
                "body" to "Links to [[Spaced Retrieval]] cleanly",
                "tags" to "pkm, memory",
                "is_draft" to "true"
            ),
            confirmed = true
        )

        var targetRecordId: String? = null
        AsyncTestAwait.awaitCondition(timeoutMs = 15_000L, description = "Tier-2 note persistence on disk") {
            val st = store.loadInstanceState(activated.pluginId, activated.installationId)
            val note = st.records["notes"]?.firstOrNull { it.fields["title"] == "Evergreen Note" }
            if (note != null && st.activeRouteId == "notes") {
                targetRecordId = note.id
                true
            } else {
                false
            }
        }
        assertNotNull("Expected Tier-2 note to persist on disk", targetRecordId)
        vm1.togglePluginRecordFlag(activated.pluginId, "notes", targetRecordId!!, favorite = true)

        AsyncTestAwait.awaitCondition(timeoutMs = 15_000L, description = "Tier-2 favorite flag persistence") {
            val note = store.loadInstanceState(activated.pluginId, activated.installationId)
                .records["notes"]?.firstOrNull { it.id == targetRecordId }
            note?.isFavorite == true
        }

        // Simulate process death by restoring only SavedStateHandle keys into fresh SanctuaryViewModel
        val restoredHandle = SavedStateHandle(mapOf("selectedPluginId" to handle1.get<String>("selectedPluginId")))
        CairnTestFixtures.clearTrackedViewModels()
        val vm2 = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, restoredHandle))
        AsyncTestAwait.awaitCondition(timeoutMs = 15_000L, description = "vm2 Tier-2 render restoration") {
            val r = vm2.activePluginRender.value
            r != null && r.activeRouteId == "notes" && !r.recordCollections["notes"].isNullOrEmpty()
        }
        AsyncTestAwait.drainMainLooper()

        val rendered = vm2.activePluginRender.value
        assertNotNull(rendered)
        assertEquals("notes", rendered!!.activeRouteId)
        assertEquals(listOf("scratchpad"), rendered.routeStack)
        val restoredNote = rendered.recordCollections["notes"]!!.first { it.id == targetRecordId }
        assertTrue(restoredNote.isFavorite)
        assertTrue(restoredNote.isDraft)
        assertEquals(listOf("pkm", "memory"), restoredNote.tags)
        assertEquals(listOf("Spaced Retrieval"), restoredNote.wikiLinks)
        assertEquals(1, rendered.wikiLinkIndex?.danglingLinks?.size)
        assertEquals("Spaced Retrieval", rendered.wikiLinkIndex?.danglingLinks?.first()?.targetTitle)
    }
}

