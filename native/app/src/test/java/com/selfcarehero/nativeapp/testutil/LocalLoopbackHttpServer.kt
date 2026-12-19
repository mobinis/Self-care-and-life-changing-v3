package com.selfcarehero.nativeapp.testutil

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class RecordedHttpRequest(
    val method: String,
    val path: String,
    val query: String?,
    val headers: Map<String, List<String>>,
    val body: String
)

data class ScriptedHttpResponse(
    val statusCode: Int = 200,
    val body: String = "{}",
    val headers: Map<String, String> = mapOf("Content-Type" to "application/json")
)

/**
 * In-process 127.0.0.1 HTTP/1.1 loopback server built strictly on java.net.ServerSocket
 * so it compiles and executes deterministically under Android/Robolectric unit test toolchains
 * without depending on desktop JDK com.sun.net.httpserver.* APIs.
 */
class LocalLoopbackHttpServer(
    private val handler: (RecordedHttpRequest) -> ScriptedHttpResponse
) : Closeable {

    val recordedRequests = CopyOnWriteArrayList<RecordedHttpRequest>()
    private val closed = AtomicBoolean(false)
    private val executor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "cairn-loopback-http").apply { isDaemon = true }
    }
    private val serverSocket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1")).apply {
        reuseAddress = true
    }

    init {
        executor.execute {
            while (!closed.get() && !serverSocket.isClosed) {
                val client = try {
                    serverSocket.accept()
                } catch (_: SocketException) {
                    break
                } catch (_: IOException) {
                    break
                }
                executor.execute {
                    handleConnection(client)
                }
            }
        }
    }

    val port: Int get() = serverSocket.localPort
    val baseUrl: String get() = "http://127.0.0.1:$port"

    private fun handleConnection(socket: Socket) {
        socket.use { conn ->
            conn.soTimeout = 10_000
            val input = BufferedInputStream(conn.getInputStream())
            val output = conn.getOutputStream()

            val headerBytes = readUntilHeaderTerminator(input) ?: return
            val headerText = String(headerBytes, StandardCharsets.ISO_8859_1)
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull()?.trim().orEmpty()
            if (requestLine.isEmpty()) return

            val requestParts = requestLine.split(' ', limit = 3)
            val method = requestParts.getOrNull(0)?.uppercase(Locale.US).orEmpty()
            val rawTarget = requestParts.getOrNull(1).orEmpty().ifBlank { "/" }
            val queryIdx = rawTarget.indexOf('?')
            val path = (if (queryIdx >= 0) rawTarget.substring(0, queryIdx) else rawTarget).ifBlank { "/" }
            val query = if (queryIdx >= 0) rawTarget.substring(queryIdx + 1) else null

            val headers = linkedMapOf<String, MutableList<String>>()
            var contentLength = 0
            var isChunked = false
            for (i in 1 until lines.size) {
                val rawLine = lines[i]
                if (rawLine.isEmpty()) break
                val colon = rawLine.indexOf(':')
                if (colon <= 0) continue
                val key = rawLine.substring(0, colon).trim()
                val value = rawLine.substring(colon + 1).trim()
                val existingKey = headers.keys.firstOrNull { it.equals(key, ignoreCase = true) } ?: key
                headers.getOrPut(existingKey) { mutableListOf() }.add(value)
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
            val bodyString = String(bodyBytes, StandardCharsets.UTF_8)

            val recorded = RecordedHttpRequest(
                method = method,
                path = path,
                query = query,
                headers = headers.mapValues { (_, values) -> values.toList() },
                body = bodyString
            )
            recordedRequests += recorded

            val reply = runCatching { handler(recorded) }.getOrElse { err ->
                ScriptedHttpResponse(500, """{"error":"${err.message ?: "handler_error"}"}""")
            }
            val replyBytes = reply.body.toByteArray(StandardCharsets.UTF_8)

            val responseHeader = buildString {
                append("HTTP/1.1 ").append(reply.statusCode).append(' ').append(reasonPhrase(reply.statusCode)).append("\r\n")
                var hasContentLength = false
                var hasConnection = false
                reply.headers.forEach { (k, v) ->
                    val sanitizedKey = k.replace("\r", "").replace("\n", "")
                    val sanitizedVal = v.replace("\r", "").replace("\n", "")
                    if (sanitizedKey.equals("Content-Length", ignoreCase = true)) {
                        hasContentLength = true
                    } else if (sanitizedKey.equals("Connection", ignoreCase = true)) {
                        hasConnection = true
                    }
                    append(sanitizedKey).append(": ").append(sanitizedVal).append("\r\n")
                }
                if (!hasContentLength) {
                    append("Content-Length: ").append(replyBytes.size).append("\r\n")
                }
                if (!hasConnection) {
                    append("Connection: close\r\n")
                }
                append("\r\n")
            }

            runCatching {
                output.write(responseHeader.toByteArray(StandardCharsets.ISO_8859_1))
                if (replyBytes.isNotEmpty()) {
                    output.write(replyBytes)
                }
                output.flush()
            }
        }
    }

    private fun readUntilHeaderTerminator(input: InputStream): ByteArray? {
        val buffer = ByteArrayOutputStream()
        var state = 0
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (buffer.size() > 0) buffer.toByteArray() else null
            }
            buffer.write(b)
            state = when (state) {
                0 -> if (b == '\r'.code) 1 else 0
                1 -> if (b == '\n'.code) 2 else if (b == '\r'.code) 1 else 0
                2 -> if (b == '\r'.code) 3 else 0
                3 -> if (b == '\n'.code) 4 else if (b == '\r'.code) 1 else 0
                else -> 0
            }
            if (state == 4) {
                return buffer.toByteArray()
            }
            if (buffer.size() > 64 * 1024) {
                throw IOException("HTTP request header exceeds 64 KiB")
            }
        }
    }

    private fun readExactBytes(input: InputStream, length: Int): ByteArray {
        val out = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(out, offset, length - offset)
            if (read == -1) throw EOFException("Unexpected EOF after $offset of $length bytes")
            offset += read
        }
        return out
    }

    private fun readChunkedBody(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        while (true) {
            val sizeLine = readLineCrLf(input) ?: break
            val semi = sizeLine.indexOf(';')
            val cleanHex = (if (semi >= 0) sizeLine.substring(0, semi) else sizeLine).trim()
            if (cleanHex.isEmpty()) continue
            val chunkSize = cleanHex.toInt(16)
            if (chunkSize <= 0) {
                // Consume trailing headers up to empty line
                while (true) {
                    val trailer = readLineCrLf(input)
                    if (trailer.isNullOrEmpty()) break
                }
                break
            }
            val chunkData = readExactBytes(input, chunkSize)
            out.write(chunkData)
            readLineCrLf(input) // consume trailing CRLF after chunk payload
        }
        return out.toByteArray()
    }

    private fun readLineCrLf(input: InputStream): String? {
        val buf = ByteArrayOutputStream()
        var prevCr = false
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (buf.size() > 0) String(buf.toByteArray(), StandardCharsets.ISO_8859_1) else null
            }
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
        503 -> "Service Unavailable"
        else -> "Status"
    }

    override fun close() {
        closed.set(true)
        runCatching { serverSocket.close() }
        runCatching { executor.shutdownNow() }
    }
}
