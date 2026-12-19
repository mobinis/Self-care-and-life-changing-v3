package com.selfcarehero.nativeapp.domain

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.UUID

data class CrashReportSnapshot(
    val crashedAtUtc: String = "",
    val threadName: String = "",
    val buildInfoLine: String = "",
    val activeScreenTourRoute: String? = null,
    val stackTraceTail: String = ""
) {
    val hasCrash: Boolean
        get() = stackTraceTail.isNotBlank() || !activeScreenTourRoute.isNullOrBlank()
}

object LocalCrashReporter {

    private const val CRASH_FILE = "crash_log_last.txt"
    private const val TOUR_PROGRESS_FILE = "screen_tour_in_progress.txt"
    private const val MAX_STACK_CHARS = 6_000
    private val HEADER_BREAK_REGEX = Regex("[\\r\\n\\u0000]+")

    internal fun sanitizeHeaderField(raw: String, maxLen: Int = 200): String {
        return CloudAiHubEngine.redactSensitiveText(raw)
            .replace(HEADER_BREAK_REGEX, " ")
            .trim()
            .take(maxLen)
    }

    internal fun redactStackTrace(raw: String): String {
        return CloudAiHubEngine.redactSensitiveText(raw)
            .replace(Regex("[\r\n]+"), "\n")
            .take(MAX_STACK_CHARS)
    }

    private fun writeTextAtomically(target: File, text: String) {
        val dir = target.parentFile ?: return
        dir.mkdirs()
        val tmp = File(dir, ".${target.name}.${UUID.randomUUID()}.tmp")
        try {
            FileOutputStream(tmp).use { out ->
                out.write(text.toByteArray(StandardCharsets.UTF_8))
                out.flush()
                runCatching { out.fd.sync() }
            }
            if (!tmp.renameTo(target)) {
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    target.writeText(text, StandardCharsets.UTF_8)
                }
            }
        } finally {
            if (tmp.exists()) runCatching { tmp.delete() }
        }
    }

    fun installGlobalHandler(context: Context, buildInfoLine: String) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                recordUncaughtException(appContext, thread, throwable, buildInfoLine)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun recordUncaughtException(
        context: Context,
        thread: Thread,
        throwable: Throwable,
        buildInfoLine: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val stack = redactStackTrace(sw.toString())
        val activeTour = readActiveTourRoute(context)?.let { sanitizeHeaderField(it, maxLen = 120) }
        val ts = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(nowMs))
        val safeThread = sanitizeHeaderField(thread.name, maxLen = 120)
        val safeBuild = sanitizeHeaderField(buildInfoLine, maxLen = 200)
        val content = buildString {
            appendLine("TIME_UTC=$ts")
            appendLine("THREAD=$safeThread")
            appendLine("BUILD=$safeBuild")
            if (!activeTour.isNullOrBlank()) {
                appendLine("TOUR_ROUTE=$activeTour")
            }
            appendLine("TRACE:")
            append(stack)
        }
        writeTextAtomically(File(context.filesDir, CRASH_FILE), content)
    }

    fun saveScreenTourRouteBeforeVisit(context: Context, route: String) {
        runCatching {
            writeTextAtomically(
                File(context.filesDir, TOUR_PROGRESS_FILE),
                sanitizeHeaderField(route, maxLen = 120)
            )
        }
    }

    fun clearScreenTourProgress(context: Context) {
        runCatching {
            File(context.filesDir, TOUR_PROGRESS_FILE).delete()
        }
    }

    fun readActiveTourRoute(context: Context): String? = runCatching {
        val f = File(context.filesDir, TOUR_PROGRESS_FILE)
        if (f.exists()) f.readText(Charsets.UTF_8).trim().takeIf { it.isNotBlank() } else null
    }.getOrNull()

    fun readLastCrashReport(context: Context): CrashReportSnapshot? = runCatching {
        val f = File(context.filesDir, CRASH_FILE)
        val interruptedRoute = readActiveTourRoute(context)
        if (!f.exists() && interruptedRoute.isNullOrBlank()) return null

        val lines = if (f.exists()) f.readLines(Charsets.UTF_8) else emptyList()
        var timeUtc = ""
        var threadName = ""
        var buildLine = ""
        var tourRoute = interruptedRoute
        val traceLines = mutableListOf<String>()
        var inTrace = false
        for (line in lines) {
            when {
                inTrace -> traceLines += line
                line.startsWith("TIME_UTC=") -> timeUtc = line.removePrefix("TIME_UTC=")
                line.startsWith("THREAD=") -> threadName = line.removePrefix("THREAD=")
                line.startsWith("BUILD=") -> buildLine = line.removePrefix("BUILD=")
                line.startsWith("TOUR_ROUTE=") -> tourRoute = line.removePrefix("TOUR_ROUTE=")
                line == "TRACE:" -> inTrace = true
            }
        }
        val snap = CrashReportSnapshot(
            crashedAtUtc = timeUtc,
            threadName = threadName,
            buildInfoLine = buildLine,
            activeScreenTourRoute = tourRoute,
            stackTraceTail = traceLines.joinToString("\n")
        )
        if (snap.hasCrash) snap else null
    }.getOrNull()

    fun clearCrashLog(context: Context) {
        runCatching { File(context.filesDir, CRASH_FILE).delete() }
        clearScreenTourProgress(context)
    }

    fun formatCrashSummary(snap: CrashReportSnapshot): String = buildString {
        if (!snap.activeScreenTourRoute.isNullOrBlank()) {
            appendLine("Crashed on screen: ${snap.activeScreenTourRoute}")
        }
        if (snap.crashedAtUtc.isNotBlank()) appendLine("Time (UTC): ${snap.crashedAtUtc}")
        if (snap.threadName.isNotBlank()) appendLine("Thread: ${snap.threadName}")
        if (snap.buildInfoLine.isNotBlank()) appendLine("Build: ${snap.buildInfoLine}")
        if (snap.stackTraceTail.isNotBlank()) {
            appendLine(snap.stackTraceTail)
        }
    }.trimEnd()
}
