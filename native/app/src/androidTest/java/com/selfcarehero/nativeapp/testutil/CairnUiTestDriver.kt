package com.selfcarehero.nativeapp.testutil

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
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
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import com.selfcarehero.nativeapp.MainActivity

/**
 * Shared Compose UI automation helpers for relentless whole-app emulator QA.
 * Intentionally avoids swallowing uncaught app crashes while handling Compose lazy
 * container scrolling cleanly so offscreen tabs/rows are genuinely clicked and rendered.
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

    /**
     * Finds and clicks a node matching [text], scrolling nested LazyLists or Scrollable
     * rows/columns if needed. Returns true if the node existed and was clicked.
     */
    fun clickTextIfPresent(
        rule: ComposeTestRule,
        text: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
        maxScrollAttempts: Int = 5
    ): Boolean {
        val matcher = hasText(text, substring = substring, ignoreCase = ignoreCase)
        if (tryClickNow(rule, matcher)) return true

        // Try scrolling any Lazy container directly to the matching node first
        val lazyContainers = rule.onAllNodes(hasScrollToIndexAction())
        val lazyCount = runCatching { lazyContainers.fetchSemanticsNodes().size }.getOrDefault(0)
        for (idx in 0 until lazyCount) {
            val scrolled = runCatching {
                lazyContainers[idx].performScrollToNode(matcher)
            }.isSuccess
            if (scrolled) {
                rule.waitForIdle()
                if (tryClickNow(rule, matcher)) return true
            }
        }

        // Fallback: gently swipe scrollable containers horizontally/vertically
        repeat(maxScrollAttempts) {
            val scrollables = rule.onAllNodes(hasScrollAction())
            val count = runCatching { scrollables.fetchSemanticsNodes().size }.getOrDefault(0)
            for (idx in 0 until minOf(count, 3)) {
                runCatching {
                    scrollables[idx].performTouchInput { swipeLeft() }
                }
                rule.waitForIdle()
                if (tryClickNow(rule, matcher)) return true
                runCatching {
                    scrollables[idx].performTouchInput { swipeUp() }
                }
                rule.waitForIdle()
                if (tryClickNow(rule, matcher)) return true
            }
        }
        return false
    }

    fun clickContentDescIfPresent(
        rule: ComposeTestRule,
        description: String,
        substring: Boolean = false
    ): Boolean {
        val matcher = hasContentDescription(description, substring = substring)
        return tryClickNow(rule, matcher)
    }

    fun assertOrClickText(rule: ComposeTestRule, text: String, substring: Boolean = false) {
        val clicked = clickTextIfPresent(rule, text, substring = substring)
        if (!clicked) {
            rule.onAllNodesWithText(text, substring = substring).onFirst().performClick()
        }
        rule.waitForIdle()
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

    fun dismissOpenOverlayIfAny(rule: ComposeTestRule) {
        listOf(
            "Close tools menu",
            "Close action sheet",
            "Close quick add",
            "Close"
        ).forEach { desc ->
            if (rule.onAllNodesWithContentDescription(desc).fetchSemanticsNodes().isNotEmpty()) {
                runCatching { rule.onAllNodesWithContentDescription(desc).onFirst().performClick() }
                rule.waitForIdle()
            }
        }
    }

    private fun tryClickNow(rule: ComposeTestRule, matcher: SemanticsMatcher): Boolean {
        val nodes = rule.onAllNodes(matcher)
        val count = runCatching { nodes.fetchSemanticsNodes().size }.getOrDefault(0)
        if (count == 0) return false
        val node = nodes.onFirst()
        runCatching { node.performScrollTo() }
        val clicked = runCatching {
            node.performClick()
            true
        }.getOrDefault(false)
        if (clicked) rule.waitForIdle()
        return clicked
    }
}
