package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.BugReportCategory
import com.selfcarehero.nativeapp.domain.BugReportEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BugReportEngineTest {

    @Test
    fun redactSensitiveTextRemovesPinsKeysTokensEmailsAmountsAndPrivateNotes() {
        val raw = """
            My PIN is 4821 and pin code=990011
            API key: AIzaSyABCDEF12345678901234567890
            Authorization: Bearer eyJhbGciOiJIUzI1NiJ9
            token=supersecret123
            email user@example.com balance $1,250.00
            journal: private personal entry
        """.trimIndent()
        val clean = BugReportEngine.redactSensitiveText(raw)
        assertFalse(clean.contains("4821"))
        assertFalse(clean.contains("990011"))
        assertFalse(clean.contains("AIzaSyABCDEF12345678901234567890"))
        assertFalse(clean.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse(clean.contains("supersecret123"))
        assertFalse(clean.contains("user@example.com"))
        assertFalse(clean.contains("1,250.00"))
        assertFalse(clean.contains("private personal entry"))
    }

    @Test
    fun stableFingerprintIgnoresLineNumberAndTimestampShifts() {
        val a = BugReportEngine.computeStableFingerprint(
            "gradle_compile", "compile", "settings", "Foo.kt:12:4 Unresolved reference 2026-12-23T10:00:00Z"
        )
        val b = BugReportEngine.computeStableFingerprint(
            "gradle_compile", "compile", "settings", "Foo.kt:99:2 Unresolved reference 2026-12-24T01:15:00Z"
        )
        assertEquals(a, b)
    }

    @Test
    fun cascadingErrorsGroupIntoOneParentIncident() {
        val grouped = BugReportEngine.groupCascadingFindings(
            listOf(
                Triple("gradle_compile", "Settings.kt:10:4", "Root error"),
                Triple("gradle_compile", "Settings.kt:22:1", "Cascade error"),
                Triple("gradle_compile", "Other.kt:5:1", "Unrelated")
            )
        )
        assertEquals(2, grouped.size)
        val settings = grouped.first { it.parentLocation == "settings.kt" }
        assertEquals(1, settings.childCount)
    }

    @Test
    fun verifiedFixedRequiresShaAndPassingRegressionTest() {
        assertFalse(BugReportEngine.canMarkVerifiedFixed("", "MyTest", true))
        assertFalse(BugReportEngine.canMarkVerifiedFixed("abc123", "", true))
        assertFalse(BugReportEngine.canMarkVerifiedFixed("abc123", "MyTest", false))
        assertTrue(BugReportEngine.canMarkVerifiedFixed("abc123", "MyTest", true))

        val report = BugReportEngine.buildSanitizedReport(
            category = BugReportCategory.BROKEN_ACTION,
            route = "plan",
            appVersion = "3.6.0",
            buildSha = "abc123",
            androidVersion = "API 35",
            deviceModel = "Pixel 6",
            screenSpec = "412x915dp",
            expectedBehavior = "Saves",
            actualBehavior = "Failed with pin 9876",
            reproSteps = "Tap Save",
            nowIso = "2026-12-23T10:00:00Z"
        )
        assertFalse(report.rawDbAttached)
        assertFalse(report.fullStateAttached)
        assertFalse(BugReportEngine.formatMarkdown(report).contains("9876"))
    }
}
