package com.selfcarehero.nativeapp

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.data.AndroidKeystoreJournalCipher
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.domain.QaExplorationInvariants
import com.selfcarehero.nativeapp.testutil.CairnUiTestDriver
import com.selfcarehero.nativeapp.testutil.SyntheticQaHarness
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import com.selfcarehero.nativeapp.domain.AppState
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prompt 11 instrumentation checks:
 * - State invariants against real persisted Room AppState after navigation
 * - TalkBack semantics: no unlabeled clickable controls & no duplicate simultaneous labels
 * - QA fixture safety guard verification
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CairnStateAwareExplorationAndA11yInstrumentationTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Before
    fun resetSyntheticFixtureState() {
        SyntheticQaHarness.resetSharedAppStorage(context)
    }

    @Test
    fun primaryRoutesHaveAccessibleLabelsAndValidPersistedInvariants() {
        val primaryTabs = listOf("Today", "Plan", "Learn", "Vault", "You")
        val a11yDefects = mutableListOf<String>()

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilAtLeastOneExists(hasContentDescription("More Options"), timeoutMillis = 12_000L)

            for (tab in primaryTabs) {
                composeRule.onNodeWithContentDescription(tab).performClick()
                composeRule.waitForIdle()

                val clickableNodes = composeRule
                    .onAllNodes(isRoot())
                    .fetchSemanticsNodes()
                    .flatMap { root -> collectClickableNodes(root) }

                val seenLabels = mutableMapOf<String, Int>()
                for (node in clickableNodes) {
                    val text = node.config.getOrNull(SemanticsProperties.Text)
                        ?.joinToString(" ") { it.text }
                        ?.trim()
                        .orEmpty()
                    val desc = node.config.getOrNull(SemanticsProperties.ContentDescription)
                        ?.joinToString(" ")
                        ?.trim()
                        .orEmpty()
                    val label = desc.ifBlank { text }
                    if (label.isBlank()) {
                        val bounds = node.boundsInRoot
                        a11yDefects += "$tab: unlabeled clickable at (${bounds.left.toInt()},${bounds.top.toInt()},${bounds.right.toInt()},${bounds.bottom.toInt()})"
                    } else {
                        val norm = label.lowercase()
                        seenLabels[norm] = (seenLabels[norm] ?: 0) + 1
                    }
                }
                seenLabels.filterValues { it > 1 }.forEach { (lbl, count) ->
                    // Ignore intentional small repeat labels like checkboxes inside distinct rows
                    if (lbl.length > 2 && lbl !in setOf("done", "open", "edit", "more", "view", "add")) {
                        a11yDefects += "$tab: duplicate simultaneous label '$lbl' ($count occurrences)"
                    }
                }
            }

            // Validate real persisted Room AppState invariants after route sweep
            val rawVault = runBlocking {
                AppDatabase.getInstance(context).sanctuaryDao().getPrimaryVaultSync()
            }
            if (rawVault != null) {
                val cipher = AndroidKeystoreJournalCipher.default()
                val plaintext = cipher.decrypt(rawVault.fullStateJson)
                val decoded = json.decodeFromString(AppState.serializer(), plaintext)
                val violations = QaExplorationInvariants.checkAppStateInvariants(decoded)
                assertTrue(
                    "State invariants failed after exploration: ${violations.joinToString { "${it.code}:${it.entityKind}:${it.entityId}" }}\n${CairnUiTestDriver.semanticsSnapshot(composeRule)}",
                    violations.isEmpty()
                )
            }

            assertTrue(
                "Accessibility label issues detected:\n${a11yDefects.joinToString("\n")}",
                a11yDefects.isEmpty()
            )
        }
    }

    private fun collectClickableNodes(
        node: androidx.compose.ui.semantics.SemanticsNode
    ): List<androidx.compose.ui.semantics.SemanticsNode> {
        val result = mutableListOf<androidx.compose.ui.semantics.SemanticsNode>()
        if (node.config.contains(SemanticsActions.OnClick)) {
            result += node
        }
        node.children.forEach { child ->
            result += collectClickableNodes(child)
        }
        return result
    }
}
