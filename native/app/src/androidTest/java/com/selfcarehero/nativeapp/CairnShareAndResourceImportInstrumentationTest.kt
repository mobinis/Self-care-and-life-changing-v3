package com.selfcarehero.nativeapp

import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.testutil.CairnUiTestDriver
import com.selfcarehero.nativeapp.testutil.SyntheticQaHarness
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CairnShareAndResourceImportInstrumentationTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun resetStorage() {
        SyntheticQaHarness.resetSharedAppStorage(context)
    }

    @Test
    fun androidShareIntentOpensCaptureReviewAndPersistsToVault() {
        val shareIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Shared Attention Paper")
            putExtra(Intent.EXTRA_TEXT, "https://arxiv.org/abs/2301.07041")
        }

        ActivityScenario.launch<MainActivity>(shareIntent).use {
            composeRule.waitUntilAtLeastOneExists(hasText("Add & Import Resources"), timeoutMillis = 12_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Shared Attention Paper", substring = true, timeoutMs = 8_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Commit Staged Resources")
            CairnUiTestDriver.requireTextVisible(composeRule, "Saved to Library", substring = true, timeoutMs = 8_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Open Saved Resources")
            // Canonical 5-tab shell routes saved resources into Vault → Resources (not the old Growth Library hub).
            composeRule.waitUntilAtLeastOneExists(hasText("Notes, records & resources"), timeoutMillis = 6_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Resources")
            composeRule.waitUntilAtLeastOneExists(hasText("Saved Resources"), timeoutMillis = 6_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Shared Attention Paper", substring = true, timeoutMs = 8_000L)
        }
    }

    @Test
    fun androidShareInvalidAndMixedUrlsIsolateErrorWithoutCrash() {
        val shareIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "https://developer.android.com/guide\nhttp://127.0.0.1/secret"
            )
        }

        ActivityScenario.launch<MainActivity>(shareIntent).use {
            composeRule.waitUntilAtLeastOneExists(hasText("Add & Import Resources"), timeoutMillis = 12_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Validation & Safety Checks (1)", timeoutMs = 6_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Commit Staged Resources", timeoutMs = 6_000L)
        }
    }

    @Test
    fun inAppCaptureFromQuickActionsAndIdempotentReimport() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasContentDescription("More Options"), timeoutMillis = 12_000L)
            composeRule.onAllNodesWithContentDescription("Quick Add").onFirst().performClick()
            composeRule.waitUntilAtLeastOneExists(hasText("Add Resource"), timeoutMillis = 6_000L)
            composeRule.onNodeWithText("Add Resource").performClick()

            composeRule.waitUntilAtLeastOneExists(hasText("Add & Import Resources"), timeoutMillis = 6_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Resource URL (https:// or http://)", timeoutMs = 6_000L)
            val urlField = composeRule.onNodeWithText("Resource URL (https:// or http://)")
            urlField.performTextInput("https://example.com/study-guide")
            urlField.performImeAction()
            composeRule.waitForIdle()
            CairnUiTestDriver.requireClickText(composeRule, "Stage Local Only")
            composeRule.waitUntilAtLeastOneExists(hasText("Review Staged Import", substring = true), timeoutMillis = 6_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Commit Staged Resources", timeoutMs = 6_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Commit Staged Resources")
            CairnUiTestDriver.requireTextVisible(composeRule, "Saved to Library (1 added", substring = true, timeoutMs = 8_000L)

            // Re-stage the exact same URL -> duplicate warning + idempotent skip on commit
            CairnUiTestDriver.requireClickText(composeRule, "Capture Another")
            composeRule.waitForIdle()
            CairnUiTestDriver.requireClickText(composeRule, "Stage Local Only")
            composeRule.waitUntilAtLeastOneExists(hasText("Review Staged Import", substring = true), timeoutMillis = 6_000L)
            CairnUiTestDriver.requireTextVisible(composeRule, "Skip duplicate", timeoutMs = 6_000L)
            CairnUiTestDriver.requireClickText(composeRule, "Commit Staged Resources")
            CairnUiTestDriver.requireTextVisible(composeRule, "1 skipped", substring = true, timeoutMs = 8_000L)
        }
    }
}
