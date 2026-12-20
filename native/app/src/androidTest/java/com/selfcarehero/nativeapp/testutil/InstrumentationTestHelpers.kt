package com.selfcarehero.nativeapp.testutil

import android.content.Context
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.fail
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.LockSupport

/**
 * Shared instrumentation helpers for Cairn's real-device/emulator suites.
 * Strictly operates on synthetic QA fixtures and isolated cache/DB namespaces
 * so production user vaults or personal files are never touched.
 */
object SyntheticQaHarness {
    private const val NANOS_PER_MS = 1_000_000L

    fun uniqueSuffix(): String = UUID.randomUUID().toString().replace("-", "").take(10)

    fun uniqueDbName(prefix: String): String = "${prefix}_${uniqueSuffix()}.db"

    fun openIsolatedDatabase(context: Context, prefix: String): Pair<String, AppDatabase> {
        val dbName = uniqueDbName(prefix)
        context.applicationContext.deleteDatabase(dbName)
        val db = AppDatabase.openTestNamespace(context.applicationContext, dbName)
        return dbName to db
    }

    fun newIsolatedCacheDir(context: Context, prefix: String): File {
        val dir = File(context.applicationContext.cacheDir, "cairn_qa_${prefix}_${uniqueSuffix()}")
        dir.mkdirs()
        return dir
    }

    /**
     * Resets the app's primary repository & DataStore using SeedDataFactory synthetic defaults
     * without deleting the live SQLite file behind AppDatabase's process-wide singleton.
     */
    fun resetSharedAppStorage(context: Context) {
        val appContext = context.applicationContext
        AlarmChannelManager.ensureChannels(appContext)
        val repo = SanctuaryRepository(appContext)
        val fresh = SeedDataFactory.createInitialState()
        runBlocking {
            repo.persistFullState(fresh)
            repo.dao.clearCompanionStores()
            repo.dao.getAlarmInstancesSync().forEach { repo.dao.deleteAlarmInstanceById(it.instanceId) }
            repo.dao.clearAlarmEvents()
            repo.settingsStore.resetToDefaults(fresh)
        }
    }

    fun awaitCondition(
        timeoutMs: Long = 10_000L,
        pollIntervalMs: Long = 20L,
        description: String = "instrumentation condition",
        condition: () -> Boolean
    ) {
        val deadlineNanos = System.nanoTime() + timeoutMs.coerceAtLeast(100L) * NANOS_PER_MS
        while (true) {
            if (condition()) return
            val remainingNanos = deadlineNanos - System.nanoTime()
            if (remainingNanos <= 0L) {
                fail("Timed out after ${timeoutMs}ms waiting for $description")
            }
            LockSupport.parkNanos(minOf(pollIntervalMs * NANOS_PER_MS, remainingNanos))
        }
    }
}

data class RecordedLoopbackRequest(
    val method: String,
    val path: String,
    val query: String,
    val headers: Map<String, List<String>>,
    val body: String
) {
    fun firstHeader(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()
}

data class ScriptedLoopbackResponse(
    val statusCode: Int = 200,
    val body: String = "{}",
    val headers: Map<String, String> = mapOf("Content-Type" to "application/json; charset=utf-8")
)

/**
 * Embedded HTTP/1.1 loopback server bound on 127.0.0.1 for testing real
 * Android HttpURLConnection clients under network_security_config.xml.
 */
class LoopbackHttpTestServer(
    private val handler: (RecordedLoopbackRequest) -> ScriptedLoopbackResponse
) : Closeable {
    private val serverSocket = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
    private val closed = AtomicBoolean(false)
    private val executor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "CairnInstrHttpLoopback").apply { isDaemon = true }
    }

    val port: Int get() = serverSocket.localPort
    val baseUrl: String get() = "http://127.0.0.1:$port"
    val recordedRequests = CopyOnWriteArrayList<RecordedLoopbackRequest>()

    init {
        executor.execute {
            while (!closed.get() && !serverSocket.isClosed) {
                val client = runCatching { serverSocket.accept() }.getOrNull() ?: break
                executor.execute { handleClient(client) }
            }
        }
    }

    private fun handleClient(socket: Socket) {
        socket.use { conn ->
            conn.soTimeout = 10_000
            val input = conn.getInputStream()
            val output = conn.getOutputStream()
            val headerBytes = readUntilHeaderTerminator(input) ?: return
            val headerText = String(headerBytes, StandardCharsets.ISO_8859_1)
            val lines = headerText.split("\r\n")
            if (lines.isEmpty()) return
            val requestParts = lines[0].split(" ")
            val method = requestParts.getOrNull(0).orEmpty().uppercase()
            val target = requestParts.getOrNull(1).orEmpty()
            val qIdx = target.indexOf('?')
            val path = if (qIdx >= 0) target.substring(0, qIdx) else target
            val query = if (qIdx >= 0) target.substring(qIdx + 1) else ""

            val headers = linkedMapOf<String, MutableList<String>>()
            var contentLength = 0
            var isChunked = false
            for (i in 1 until lines.size) {
                val line = lines[i]
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon <= 0) continue
                val key = line.substring(0, colon).trim()
                val value = line.substring(colon + 1).trim()
                val canonicalKey = headers.keys.firstOrNull { it.equals(key, ignoreCase = true) } ?: key
                headers.getOrPut(canonicalKey) { mutableListOf() }.add(value)
                if (key.equals("Content-Length", ignoreCase = true)) {
                    contentLength = value.toIntOrNull()?.coerceAtLeast(0) ?: 0
                } else if (key.equals("Transfer-Encoding", ignoreCase = true) && value.contains("chunked", ignoreCase = true)) {
                    isChunked = true
                }
            }

            val bodyBytes = when {
                isChunked -> readChunkedBody(input)
                contentLength > 0 -> readExactBytes(input, contentLength)
                else -> ByteArray(0)
            }
            val recorded = RecordedLoopbackRequest(
                method = method,
                path = path,
                query = query,
                headers = headers.mapValues { it.value.toList() },
                body = String(bodyBytes, StandardCharsets.UTF_8)
            )
            recordedRequests += recorded

            val reply = runCatching { handler(recorded) }.getOrElse { err ->
                ScriptedLoopbackResponse(500, """{"error":"${err.message ?: "loopback_handler_error"}"}""")
            }
            val replyBytes = reply.body.toByteArray(StandardCharsets.UTF_8)
            val responseHeader = buildString {
                append("HTTP/1.1 ").append(reply.statusCode).append(' ').append(reasonPhrase(reply.statusCode)).append("\r\n")
                var hasLength = false
                var hasConn = false
                reply.headers.forEach { (k, v) ->
                    val cleanKey = k.replace("\r", "").replace("\n", "")
                    val cleanVal = v.replace("\r", "").replace("\n", "")
                    if (cleanKey.equals("Content-Length", ignoreCase = true)) hasLength = true
                    if (cleanKey.equals("Connection", ignoreCase = true)) hasConn = true
                    append(cleanKey).append(": ").append(cleanVal).append("\r\n")
                }
                if (!hasLength) append("Content-Length: ").append(replyBytes.size).append("\r\n")
                if (!hasConn) append("Connection: close\r\n")
                append("\r\n")
            }
            runCatching {
                output.write(responseHeader.toByteArray(StandardCharsets.ISO_8859_1))
                if (replyBytes.isNotEmpty()) output.write(replyBytes)
                output.flush()
            }
        }
    }

    private fun readUntilHeaderTerminator(input: InputStream): ByteArray? {
        val buffer = ByteArrayOutputStream()
        var state = 0
        while (true) {
            val b = input.read()
            if (b == -1) return if (buffer.size() > 0) buffer.toByteArray() else null
            buffer.write(b)
            state = when (state) {
                0 -> if (b == '\r'.code) 1 else 0
                1 -> if (b == '\n'.code) 2 else if (b == '\r'.code) 1 else 0
                2 -> if (b == '\r'.code) 3 else 0
                3 -> if (b == '\n'.code) 4 else if (b == '\r'.code) 1 else 0
                else -> 0
            }
            if (state == 4) return buffer.toByteArray()
            if (buffer.size() > 64 * 1024) throw IOException("Header exceeded 64 KiB")
        }
    }

    private fun readExactBytes(input: InputStream, length: Int): ByteArray {
        val out = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(out, offset, length - offset)
            if (read == -1) throw EOFException("Unexpected EOF after $offset bytes")
            offset += read
        }
        return out
    }

    private fun readChunkedBody(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        while (true) {
            val sizeLine = readLineCrLf(input) ?: break
            val cleanHex = sizeLine.substringBefore(';').trim()
            if (cleanHex.isEmpty()) continue
            val size = cleanHex.toInt(16)
            if (size <= 0) {
                while (true) {
                    val trailer = readLineCrLf(input)
                    if (trailer.isNullOrEmpty()) break
                }
                break
            }
            out.write(readExactBytes(input, size))
            readLineCrLf(input)
        }
        return out.toByteArray()
    }

    private fun readLineCrLf(input: InputStream): String? {
        val buf = ByteArrayOutputStream()
        var prevCr = false
        while (true) {
            val b = input.read()
            if (b == -1) return if (buf.size() > 0) String(buf.toByteArray(), StandardCharsets.ISO_8859_1) else null
            if (b == '\n'.code) {
                val raw = buf.toByteArray()
                val end = if (prevCr && raw.isNotEmpty()) raw.size - 1 else raw.size
                return String(raw, 0, end, StandardCharsets.ISO_8859_1)
            }
            prevCr = b == '\r'.code
            buf.write(b)
        }
    }

    private fun reasonPhrase(status: Int): String = when (status) {
        200 -> "OK"
        201 -> "Created"
        204 -> "No Content"
        302 -> "Found"
        400 -> "Bad Request"
        401 -> "Unauthorized"
        403 -> "Forbidden"
        404 -> "Not Found"
        429 -> "Too Many Requests"
        500 -> "Internal Server Error"
        else -> "Status"
    }

    override fun close() {
        closed.set(true)
        runCatching { serverSocket.close() }
        runCatching { executor.shutdownNow() }
    }
}
