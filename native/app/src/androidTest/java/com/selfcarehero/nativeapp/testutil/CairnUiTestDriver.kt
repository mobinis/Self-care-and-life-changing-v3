package com.selfcarehero.nativeapp.testutil

import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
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
import com.selfcarehero.nativeapp.domain.QaScreenContract
import org.junit.Assert.assertTrue

/**
 * Shared Compose UI automation helpers for relentless whole-app emulator QA.
 * Intentionally avoids swallowing uncaught app crashes and fails loudly via requireClick*
 * when expected controls, tabs, or overlays are missing or unclickable.
 */
@OptIn(ExperimentalTestApi::class)
object CairnUiTestDriver {

    @Volatile
    private var lastClickFailureDetail: String? = null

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
     * Captures a bounded, PIN-redacted summary of visible Compose semantics nodes
     * so missing/unclickable control failures fail loudly with actionable evidence.
     */
    fun semanticsSnapshot(rule: ComposeTestRule, maxNodes: Int = 25): String {
        val dialogNodes = runCatching {
            rule.onAllNodes(hasAnyAncestor(isDialog()), useUnmergedTree = false)
                .fetchSemanticsNodes()
        }.getOrElse { emptyList() }
        val allNodes = runCatching {
            rule.onAllNodes(SemanticsMatcher("all nodes") { true }, useUnmergedTree = false)
                .fetchSemanticsNodes()
        }.getOrElse { err ->
            return "snapshot_error=${err::class.simpleName}:${err.message}"
        }
        val orderedNodes = if (dialogNodes.isNotEmpty()) dialogNodes + allNodes else allNodes
        val items = orderedNodes.mapNotNull { node ->
            val desc = node.config.getOrNull(SemanticsProperties.ContentDescription)
                ?.joinToString(",").orEmpty()
            val text = node.config.getOrNull(SemanticsProperties.Text)
                ?.joinToString(",") { it.text }.orEmpty()
            val role = node.config.getOrNull(SemanticsProperties.Role)?.toString().orEmpty()
            val disabled = node.config.getOrNull(SemanticsProperties.Disabled) != null
            if (desc.isBlank() && text.isBlank()) {
                null
            } else {
                val safeText = if (text.length == 4 && text.all { it.isDigit() }) "<redacted-4>" else text
                val flags = if (disabled) " [DISABLED]" else ""
                val roleTag = if (role.isNotBlank()) "($role)" else ""
                "$roleTag desc=[$desc] text=[$safeText]$flags"
            }
        }.distinct().take(maxNodes)
        return "nodes=${allNodes.size} dialogNodes=${dialogNodes.size}: ${items.joinToString(" | ")}"
    }

    fun diagnoseMatcherFailure(
        rule: ComposeTestRule,
        matcher: SemanticsMatcher,
        label: String
    ): String {
        val dialogOpen = hasActiveDialog(rule)
        val scopedNodes = runCatching {
            rule.onAllNodes(scopeToActiveWindow(matcher, dialogOpen)).fetchSemanticsNodes()
        }.getOrElse { emptyList() }
        val matchedNodes = runCatching {
            rule.onAllNodes(matcher).fetchSemanticsNodes()
        }.getOrElse { emptyList() }
        val reason = when {
            dialogOpen && scopedNodes.isEmpty() && matchedNodes.isNotEmpty() -> "COVERED_BY_ACTIVE_DIALOG"
            matchedNodes.isEmpty() -> "NOT_FOUND"
            matchedNodes.all { it.config.getOrNull(SemanticsProperties.Disabled) != null } -> "FOUND_BUT_DISABLED"
            matchedNodes.none { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick) != null } -> "FOUND_BUT_NOT_CLICKABLE"
            else -> "CLICK_FAILED_OR_COVERED"
        }
        val errSuffix = lastClickFailureDetail?.let { " clickErr=[$it]" }.orEmpty()
        return "target='$label' reason=$reason activeDialog=$dialogOpen scoped=${scopedNodes.size} matched=${matchedNodes.size}$errSuffix ui=[${semanticsSnapshot(rule)}]"
    }

    /**
     * Strictly clicks a tab (`Role.Tab`), scrolling horizontal/vertical Lazy containers if needed.
     * Fails the test immediately with a semantics snapshot if the tab is missing or unclickable.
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
            "Expected Role.Tab '$label' (substring=$substring) to exist and be clickable. ${if (!clicked) diagnoseMatcherFailure(rule, strictMatcher, label) else ""}",
            clicked
        )
    }

    /**
     * Strictly clicks a node matching [text] (preferring clickable nodes first), scrolling if needed.
     * Fails loudly with a semantics snapshot if the expected UI element cannot be clicked.
     */
    fun requireClickText(
        rule: ComposeTestRule,
        text: String,
        substring: Boolean = false,
        ignoreCase: Boolean = false,
        maxScrollAttempts: Int = 5
    ) {
        val textMatch = hasText(text, substring = substring, ignoreCase = ignoreCase)
        val clicked = clickTextIfPresent(
            rule = rule,
            text = text,
            substring = substring,
            ignoreCase = ignoreCase,
            maxScrollAttempts = maxScrollAttempts
        )
        assertTrue(
            "Expected clickable UI node matching text '$text' (substring=$substring). ${if (!clicked) diagnoseMatcherFailure(rule, textMatch, text) else ""}",
            clicked
        )
    }

    fun requireClickContentDesc(
        rule: ComposeTestRule,
        description: String,
        substring: Boolean = false,
        maxScrollAttempts: Int = 4
    ) {
        val matcher = hasContentDescription(description, substring = substring)
        val clicked = clickByMatcher(rule, matcher, maxScrollAttempts)
        assertTrue(
            "Expected clickable UI node with contentDescription '$description' (substring=$substring). ${if (!clicked) diagnoseMatcherFailure(rule, matcher, description) else ""}",
            clicked
        )
    }

    fun requireTextVisible(
        rule: ComposeTestRule,
        text: String,
        substring: Boolean = false,
        timeoutMs: Long = 8_000L
    ) {
        val visible = assertTextVisibleOrScroll(
            rule = rule,
            text = text,
            substring = substring,
            timeoutMs = timeoutMs
        )
        assertTrue(
            "Expected visible text '$text' (substring=$substring). ${if (!visible) diagnoseMatcherFailure(rule, hasText(text, substring = substring), text) else ""}",
            visible
        )
    }

    /**
     * Asserts a route or GrowthHub screen satisfies its canonical QaScreenContract anchors
     * and fails loudly with a semantics snapshot if any required anchor or control is missing.
     */
    fun requireVerifyContract(
        rule: ComposeTestRule,
        contract: QaScreenContract,
        timeoutMs: Long = 10_000L
    ) {
        requireTextVisible(rule, contract.titleAnchor, substring = false, timeoutMs = timeoutMs)
        contract.requiredControls.forEach { control ->
            val descMatcher = hasContentDescription(control.label, substring = true)
            val textMatcher = hasText(control.label, substring = true)
            val combined = if (control.role.equals("Tab", ignoreCase = true)) {
                tabMatcher(control.label, substring = true) or descMatcher
            } else {
                descMatcher or textMatcher
            }
            val exists = runCatching {
                rule.waitUntilAtLeastOneExists(combined, timeoutMillis = 4_000L)
                true
            }.getOrDefault(false)
            assertTrue(
                "Contract '${contract.id}' missing required ${control.role} '${control.label}'. ${if (!exists) diagnoseMatcherFailure(rule, combined, control.label) else ""}",
                exists
            )
        }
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

    private fun hasActiveDialog(rule: ComposeTestRule): Boolean {
        return runCatching {
            rule.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)
    }

    private fun scopeToActiveWindow(matcher: SemanticsMatcher, dialogOpen: Boolean): SemanticsMatcher {
        return if (dialogOpen) matcher and hasAnyAncestor(isDialog()) else matcher
    }

    fun assertTextVisibleOrScroll(
        rule: ComposeTestRule,
        text: String,
        substring: Boolean = false,
        timeoutMs: Long = 8_000L
    ): Boolean {
        val dialogOpen = hasActiveDialog(rule)
        val matcher = scopeToActiveWindow(hasText(text, substring = substring), dialogOpen)
        if (runCatching { rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)) {
            return true
        }
        val lazyContainers = rule.onAllNodes(scopeToActiveWindow(hasScrollToIndexAction(), dialogOpen))
        val lazyCount = runCatching { lazyContainers.fetchSemanticsNodes().size }.getOrDefault(0)
        for (idx in 0 until lazyCount) {
            val found = runCatching {
                lazyContainers[idx].performScrollToNode(matcher)
                true
            }.getOrDefault(false)
            if (found) {
                rule.waitForIdle()
                runCatching { rule.onAllNodes(matcher).onFirst().performScrollTo() }
                rule.waitForIdle()
                val visibleNow = runCatching {
                    rule.waitUntilAtLeastOneExists(matcher, timeoutMillis = minOf(timeoutMs, 2_000L))
                    true
                }.getOrDefault(false)
                if (visibleNow) return true
            }
        }
        val verticalScrollable = scopeToActiveWindow(
            SemanticsMatcher("Vertical Scrollable") { node ->
                node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null
            },
            dialogOpen
        )
        val initialVerticalCount = runCatching {
            rule.onAllNodes(verticalScrollable).fetchSemanticsNodes().size
        }.getOrDefault(0)
        if (initialVerticalCount > 0) {
            repeat(6) {
                val vNodes = rule.onAllNodes(verticalScrollable)
                val vCount = runCatching { vNodes.fetchSemanticsNodes().size }.getOrDefault(0)
                if (vCount == 0) return@repeat
                runCatching { vNodes[0].performTouchInput { swipeUp() } }
                rule.waitForIdle()
                if (runCatching { rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)) {
                    return true
                }
            }
        }
        return runCatching {
            rule.waitUntilAtLeastOneExists(matcher, timeoutMillis = minOf(timeoutMs, 3_000L))
            true
        }.getOrDefault(false)
    }

    fun assertOnHomeToday(
        rule: ComposeTestRule,
        contextMessage: String = "Expected Home Today destination"
    ) {
        rule.waitUntilAtLeastOneExists(tabMatcher("Now"), timeoutMillis = 8_000L)
        rule.waitUntilAtLeastOneExists(hasContentDescription("More Options"), timeoutMillis = 6_000L)
        assertTrue(
            "$contextMessage: Back button must not be visible on Home Today (${semanticsSnapshot(rule)})",
            rule.onAllNodesWithContentDescription("Back to ", substring = true).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "$contextMessage: Encrypted Vault error overlay must not be visible",
            rule.onAllNodes(hasText("Encrypted Vault Attention Needed")).fetchSemanticsNodes().isEmpty()
        )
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
            "Close resource capture",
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
                    rule.onAllNodes(
                        hasText("Offline Workspace Templates") or hasText("Studio V3 Templates")
                    ).fetchSemanticsNodes().isNotEmpty()
                }.getOrDefault(false)
                if (templatesDialogOpen || hasActiveDialog(rule)) {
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
        lastClickFailureDetail = null
        val dialogOpen = hasActiveDialog(rule)
        val scopedMatcher = scopeToActiveWindow(matcher, dialogOpen)
        if (tryClickNow(rule, scopedMatcher)) return true

        val horizontalLazy = scopeToActiveWindow(
            hasScrollToIndexAction() and SemanticsMatcher("Horizontal ScrollAxisRange") { node ->
                node.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null
            },
            dialogOpen
        )
        val verticalLazy = scopeToActiveWindow(
            hasScrollToIndexAction() and SemanticsMatcher("Vertical ScrollAxisRange") { node ->
                node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null
            },
            dialogOpen
        )

        val hasHorizontalLazy = runCatching {
            rule.onAllNodes(horizontalLazy).fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)

        // 1) Try scrolling visible horizontal LazyRows directly (never disturbing outer vertical LazyColumn).
        if (hasHorizontalLazy && tryScrollLazyContainers(rule, horizontalLazy, scopedMatcher)) return true

        // 2) Try jumping vertical LazyColumns directly to the target (for nested sub-tabs or below-the-fold rows).
        if (tryScrollLazyContainers(rule, verticalLazy, scopedMatcher)) return true

        // 3) Return vertical LazyColumns to index 0 as a fallback so a top CairnDomainTabStrip
        //    scrolled off-screen above the fold is re-composed before retrying horizontal LazyRows.
        val vContainers = rule.onAllNodes(verticalLazy)
        val vCount = runCatching { vContainers.fetchSemanticsNodes().size }.getOrDefault(0)
        if (vCount > 0) {
            for (idx in 0 until vCount) {
                if (runCatching { vContainers[idx].performScrollToIndex(0) }.isSuccess) {
                    rule.waitForIdle()
                    if (tryClickNow(rule, scopedMatcher)) return true
                    if (tryScrollLazyContainers(rule, horizontalLazy, scopedMatcher)) return true
                }
            }
        }

        // 4) Fallback: swipe axis-aware scrollables without mixing vertical swipes onto horizontal tab strips.
        val horizontalScrollable = scopeToActiveWindow(
            SemanticsMatcher("Horizontal Scrollable") { node ->
                node.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null
            },
            dialogOpen
        )
        val verticalScrollable = scopeToActiveWindow(
            SemanticsMatcher("Vertical Scrollable") { node ->
                node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null
            },
            dialogOpen
        )

        val boundedAttempts = minOf(maxScrollAttempts, 4)
        val hasHScroll = runCatching {
            rule.onAllNodes(horizontalScrollable).fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)
        if (hasHScroll) {
            repeat(boundedAttempts) {
                val hNodes = rule.onAllNodes(horizontalScrollable)
                val hCount = runCatching { hNodes.fetchSemanticsNodes().size }.getOrDefault(0)
                if (hCount == 0) return@repeat
                for (idx in 0 until minOf(hCount, 2)) {
                    runCatching { hNodes[idx].performTouchInput { swipeLeft() } }
                    rule.waitForIdle()
                    if (tryClickNow(rule, scopedMatcher)) return true
                }
            }
            repeat(boundedAttempts) {
                val hNodes = rule.onAllNodes(horizontalScrollable)
                val hCount = runCatching { hNodes.fetchSemanticsNodes().size }.getOrDefault(0)
                if (hCount == 0) return@repeat
                for (idx in 0 until minOf(hCount, 2)) {
                    runCatching { hNodes[idx].performTouchInput { swipeRight() } }
                    rule.waitForIdle()
                    if (tryClickNow(rule, scopedMatcher)) return true
                }
            }
        }
        val hasVScroll = runCatching {
            rule.onAllNodes(verticalScrollable).fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)
        if (hasVScroll) {
            repeat(boundedAttempts) {
                val vNodes = rule.onAllNodes(verticalScrollable)
                val vCount = runCatching { vNodes.fetchSemanticsNodes().size }.getOrDefault(0)
                if (vCount == 0) return@repeat
                runCatching { vNodes[0].performTouchInput { swipeUp() } }
                rule.waitForIdle()
                if (tryClickNow(rule, scopedMatcher)) return true
                if (hasHorizontalLazy && tryScrollLazyContainers(rule, horizontalLazy, scopedMatcher)) return true
            }
            repeat(boundedAttempts) {
                val vNodes = rule.onAllNodes(verticalScrollable)
                val vCount = runCatching { vNodes.fetchSemanticsNodes().size }.getOrDefault(0)
                if (vCount == 0) return@repeat
                runCatching { vNodes[0].performTouchInput { swipeDown() } }
                rule.waitForIdle()
                if (tryClickNow(rule, scopedMatcher)) return true
                if (hasHorizontalLazy && tryScrollLazyContainers(rule, horizontalLazy, scopedMatcher)) return true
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
        runCatching { node.performScrollTo() }.onFailure { err ->
            lastClickFailureDetail = "scroll:${err::class.simpleName}:${err.message?.take(120)}"
        }
        rule.waitForIdle()
        val clicked = runCatching {
            node.performClick()
            true
        }.onFailure { err ->
            lastClickFailureDetail = "click:${err::class.simpleName}:${err.message?.take(120)}"
        }.getOrDefault(false)
        if (clicked) rule.waitForIdle()
        return clicked
    }
}
