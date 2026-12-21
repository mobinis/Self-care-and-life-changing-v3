package com.selfcarehero.nativeapp.testutil

import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.MainActivity
import org.junit.Assert.assertTrue

/**
 * Shared Compose UI automation helpers for relentless whole-app emulator QA.
 * Intentionally avoids swallowing uncaught app crashes and fails loudly via requireClick*
 * when expected controls, tabs, or overlays are missing or unclickable.
 */
@OptIn(ExperimentalTestApi::class)
object CairnUiTestDriver {

    fun routeIntent(context: Context, route: String, hub: String? = null): Intent {
        return Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_ROUTE, route)
            if (!hub.isNullOrBlank()) {
                putExtra(MainActivity.EXTRA_OPEN_HUB, hub)
            }
        }
    }

    fun waitForHomeChrome(rule: ComposeTestRule, timeoutMs: Long = 12_000L) {
        rule.waitUntilAtLeastOneExists(hasContentDescription("More Options"), timeoutMillis = timeoutMs)
        rule.waitForIdle()
    }

    fun hasRole(role: Role): SemanticsMatcher {
        return SemanticsMatcher("Role == $role") { node ->
            node.config.getOrNull(SemanticsProperties.Role) == role
        }
    }

    fun tabMatcher(label: String, substring: Boolean = false, ignoreCase: Boolean = false): SemanticsMatcher {
        val textMatch = hasText(label, substring = substring, ignoreCase = ignoreCase)
        val descMatch = hasContentDescription(label, substring = substring, ignoreCase = ignoreCase)
        return hasRole(Role.Tab) and (descMatch or textMatch or hasAnyDescendant(textMatch))
    }

    /**
     * Strictly clicks a tab (`Role.Tab`), scrolling horizontal/vertical Lazy containers if needed.
     * Fails the test immediately if the tab is missing or unclickable so broken navigation is never masked.
     */
    fun requireClickTab(
        rule: ComposeTestRule,
        label: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
        maxScrollAttempts: Int = 5
    ) {
        val strictMatcher = tabMatcher(label, substring = substring, ignoreCase = ignoreCase)
        val clicked = clickByMatcher(rule, strictMatcher, maxScrollAttempts)
        assertTrue(
            "Expected Role.Tab '$label' (substring=$substring) to exist and be clickable",
            clicked
        )
    }

    /**
     * Strictly clicks a node matching [text] (preferring clickable nodes first), scrolling if needed.
     * Fails loudly if the expected UI element cannot be clicked.
     */
    fun requireClickText(
        rule: ComposeTestRule,
        text: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
        maxScrollAttempts: Int = 5
    ) {
        val clicked = clickTextIfPresent(
            rule = rule,
            text = text,
            substring = substring,
            ignoreCase = ignoreCase,
            maxScrollAttempts = maxScrollAttempts
        )
        assertTrue(
            "Expected clickable UI node matching text '$text' (substring=$substring)",
            clicked
        )
    }

    fun requireClickContentDesc(
        rule: ComposeTestRule,
        description: String,
        substring: Boolean = false,
        maxScrollAttempts: Int = 4
    ) {
        val clicked = clickByMatcher(
            rule,
            hasContentDescription(description, substring = substring),
            maxScrollAttempts
        )
        assertTrue(
            "Expected clickable UI node with contentDescription '$description' (substring=$substring)",
            clicked
        )
    }

    fun clickTextIfPresent(
        rule: ComposeTestRule,
        text: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
        maxScrollAttempts: Int = 5
    ): Boolean {
        val textMatch = hasText(text, substring = substring, ignoreCase = ignoreCase)
        val clickableMatch = textMatch and hasClickAction()
        if (clickByMatcher(rule, clickableMatch, maxScrollAttempts = 1)) return true
        return clickByMatcher(rule, textMatch, maxScrollAttempts = maxScrollAttempts)
    }

    fun clickContentDescIfPresent(
        rule: ComposeTestRule,
        description: String,
        substring: Boolean = false
    ): Boolean {
        val matcher = hasContentDescription(description, substring = substring)
        return tryClickNow(rule, matcher)
    }

    fun clickContentDescOrScroll(
        rule: ComposeTestRule,
        description: String,
        substring: Boolean = false,
        maxScrollAttempts: Int = 6
    ): Boolean {
        val matcher = hasContentDescription(description, substring = substring)
        return clickByMatcher(rule, matcher, maxScrollAttempts)
    }

    fun assertTextVisibleOrScroll(
        rule: ComposeTestRule,
        text: String,
        substring: Boolean = false,
        timeoutMs: Long = 8_000L
    ): Boolean {
        val matcher = hasText(text, substring = substring)
        val immediate = runCatching {
            rule.waitUntilAtLeastOneExists(matcher, timeoutMillis = timeoutMs)
            true
        }.getOrDefault(false)
        if (immediate) return true
        val lazyContainers = rule.onAllNodes(hasScrollToIndexAction())
        val lazyCount = runCatching { lazyContainers.fetchSemanticsNodes().size }.getOrDefault(0)
        for (idx in 0 until lazyCount) {
            val found = runCatching {
                lazyContainers[idx].performScrollToNode(matcher)
                true
            }.getOrDefault(false)
            if (found) {
                rule.waitForIdle()
                return true
            }
        }
        return false
    }

    /**
     * Dismisses any modal, bottom sheet, overlay, or dialog using Cairn's real semantics labels
     * plus visible modal action buttons ("Done", "Close", "Dismiss", "Back", "Keep Running", "Cancel").
     */
    fun dismissOpenOverlayIfAny(rule: ComposeTestRule) {
        val closeDescriptions = listOf(
            "Close tools menu",
            "Close action sheet",
            "Close quick add",
            "Close Life Toolkit",
            "Close Reward Store",
            "Close Pocket Wins Jar",
            "Close Life Constellation",
            "Close Thought Reframe",
            "Close Evening Closure",
            "Close connection composer",
            "Close hour details",
            "Close guided builder",
            "Close editor",
            "Close Life Atlas workspace",
            "Close tracker editor",
            "Close Guide",
            "Close Version History",
            "Close"
        )
        repeat(2) {
            var dismissedAny = false
            closeDescriptions.forEach { desc ->
                if (runCatching { rule.onAllNodesWithContentDescription(desc).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)) {
                    if (runCatching { rule.onAllNodesWithContentDescription(desc).onFirst().performClick() }.isSuccess) {
                        dismissedAny = true
                        rule.waitForIdle()
                    }
                }
            }
            listOf("Done", "Dismiss", "Keep Running", "Back", "Close").forEach { btnText ->
                val nodes = rule.onAllNodes(hasText(btnText) and hasClickAction())
                if (runCatching { nodes.fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)) {
                    if (runCatching { nodes.onFirst().performClick() }.isSuccess) {
                        dismissedAny = true
                        rule.waitForIdle()
                    }
                }
            }
            if (!dismissedAny) {
                val templatesDialogOpen = runCatching {
                    rule.onAllNodes(hasText("Studio V3 Templates")).fetchSemanticsNodes().isNotEmpty()
                }.getOrDefault(false)
                if (templatesDialogOpen) {
                    runCatching {
                        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                    }
                    rule.waitForIdle()
                }
                return
            }
        }
    }

    private fun clickByMatcher(
        rule: ComposeTestRule,
        matcher: SemanticsMatcher,
        maxScrollAttempts: Int = 5
    ): Boolean {
        if (tryClickNow(rule, matcher)) return true

        val horizontalLazy = hasScrollToIndexAction() and SemanticsMatcher("Horizontal ScrollAxisRange") { node ->
            node.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null
        }
        val verticalLazy = hasScrollToIndexAction() and SemanticsMatcher("Vertical ScrollAxisRange") { node ->
            node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null
        }

        // 1) Try scrolling visible horizontal LazyRows directly (never disturbing outer vertical LazyColumn).
        if (tryScrollLazyContainers(rule, horizontalLazy, matcher)) return true

        // 2) Try jumping vertical LazyColumns directly to the target (for nested sub-tabs or below-the-fold rows).
        if (tryScrollLazyContainers(rule, verticalLazy, matcher)) return true

        // 3) If previous interactions scrolled a screen header/tab strip off the top, return vertical LazyColumns to index 0 and retry horizontal LazyRows.
        val vContainers = rule.onAllNodes(verticalLazy)
        val vCount = runCatching { vContainers.fetchSemanticsNodes().size }.getOrDefault(0)
        for (idx in 0 until vCount) {
            if (runCatching { vContainers[idx].performScrollToIndex(0) }.isSuccess) {
                rule.waitForIdle()
                if (tryClickNow(rule, matcher)) return true
                if (tryScrollLazyContainers(rule, horizontalLazy, matcher)) return true
            }
        }

        // 4) Fallback: swipe axis-aware scrollables without mixing vertical swipes onto horizontal tab strips.
        val horizontalScrollable = SemanticsMatcher("Horizontal Scrollable") { node ->
            node.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null
        }
        val verticalScrollable = SemanticsMatcher("Vertical Scrollable") { node ->
            node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null
        }

        repeat(maxScrollAttempts) {
            val hNodes = rule.onAllNodes(horizontalScrollable)
            val hCount = runCatching { hNodes.fetchSemanticsNodes().size }.getOrDefault(0)
            for (idx in 0 until minOf(hCount, 4)) {
                runCatching { hNodes[idx].performTouchInput { swipeLeft() } }
                rule.waitForIdle()
                if (tryClickNow(rule, matcher)) return true
            }
        }
        repeat(minOf(maxScrollAttempts, 3)) {
            val hNodes = rule.onAllNodes(horizontalScrollable)
            val hCount = runCatching { hNodes.fetchSemanticsNodes().size }.getOrDefault(0)
            for (idx in 0 until minOf(hCount, 4)) {
                runCatching { hNodes[idx].performTouchInput { swipeRight() } }
                rule.waitForIdle()
                if (tryClickNow(rule, matcher)) return true
            }
        }
        repeat(maxScrollAttempts) {
            val vNodes = rule.onAllNodes(verticalScrollable)
            val vCount = runCatching { vNodes.fetchSemanticsNodes().size }.getOrDefault(0)
            for (idx in 0 until minOf(vCount, 3)) {
                runCatching { vNodes[idx].performTouchInput { swipeUp() } }
                rule.waitForIdle()
                if (tryClickNow(rule, matcher)) return true
                if (tryScrollLazyContainers(rule, horizontalLazy, matcher)) return true
            }
        }
        repeat(minOf(maxScrollAttempts, 3)) {
            val vNodes = rule.onAllNodes(verticalScrollable)
            val vCount = runCatching { vNodes.fetchSemanticsNodes().size }.getOrDefault(0)
            for (idx in 0 until minOf(vCount, 3)) {
                runCatching { vNodes[idx].performTouchInput { swipeDown() } }
                rule.waitForIdle()
                if (tryClickNow(rule, matcher)) return true
                if (tryScrollLazyContainers(rule, horizontalLazy, matcher)) return true
            }
        }
        return false
    }

    private fun tryScrollLazyContainers(
        rule: ComposeTestRule,
        containerMatcher: SemanticsMatcher,
        targetMatcher: SemanticsMatcher
    ): Boolean {
        val containers = rule.onAllNodes(containerMatcher)
        val count = runCatching { containers.fetchSemanticsNodes().size }.getOrDefault(0)
        for (idx in 0 until count) {
            val scrolled = runCatching {
                containers[idx].performScrollToNode(targetMatcher)
            }.isSuccess
            if (scrolled) {
                rule.waitForIdle()
                if (tryClickNow(rule, targetMatcher)) return true
            }
        }
        return false
    }

    private fun tryClickNow(rule: ComposeTestRule, matcher: SemanticsMatcher): Boolean {
        val nodes = rule.onAllNodes(matcher)
        val count = runCatching { nodes.fetchSemanticsNodes().size }.getOrDefault(0)
        if (count == 0) return false
        val node = nodes.onFirst()
        runCatching { node.performScrollTo() }
        rule.waitForIdle()
        val clicked = runCatching {
            node.performClick()
            true
        }.getOrDefault(false)
        if (clicked) rule.waitForIdle()
        return clicked
    }
}
