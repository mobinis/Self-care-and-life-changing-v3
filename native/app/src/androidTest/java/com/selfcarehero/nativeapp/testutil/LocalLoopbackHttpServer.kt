/**
 * AndroidTest variant of the loopback HTTP fixture.
 *
 * The JVM/Robolectric variant with the same simple API
 * (scripted response supplier, baseUrl, recordedRequests) lives in
 * src/test/.../testutil/LocalLoopbackHttpServer.kt; androidTest cannot
 * see src/test classes and the repo duplicate checker forbids identical
 * FQNs across test source sets, hence the `.android` package. Keep the
 * consumed surface compatible: constructor script lambda, baseUrl,
 * recordedRequests with path/headers/body, Closeable.use.
 */
package com.selfcarehero.nativeapp.testutil.android

import java.io.BufferedReader
import java.io.Closeable
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** One canned HTTP response served by [LocalLoopbackHttpServer]. */
data class ScriptedHttpResponse(
    val statusCode: Int = 200,
    val body: String = ""
)

/** A request captured by [LocalLoopbackHttpServer] for assertions. */
data class RecordedHttpRequest(
    val method: String,
    val path: String,
    val headers: Map<String, String>,
    val body: String
)

/**
 * Minimal single-purpose HTTP server bound to 127.0.0.1 on an ephemeral port.
 *
 * Serves the scripted response for every request and records requests so
 * instrumentation tests can assert on wire format (path, headers, body)
 * without any external network access. Requests are handled sequentially
 * on one daemon thread, which is sufficient for scripted transport tests.
 */
class LocalLoopbackHttpServer(
    private val script: () -> ScriptedHttpResponse
) : Closeable {

    private val serverSocket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))

    val baseUrl: String = "http://127.0.0.1:${serverSocket.localPort}"

    private val recorded = CopyOnWriteArrayList<RecordedHttpRequest>()

    val recordedRequests: List<RecordedHttpRequest>
        get() = recorded.toList()

    @Volatile
    private var closed = false

    private val worker = thread(start = true, isDaemon = true, name = "cairn-loopback-http") {
        acceptLoop()
    }

    private fun acceptLoop() {
        while (!closed) {
            val socket = try {
                serverSocket.accept()
            } catch (err: SocketException) {
                if (closed) break else continue
            } catch (err: Exception) {
                if (closed) break else continue
            }
            try {
                handle(socket)
            } catch (err: Exception) {
                android.util.Log.w("LoopbackHttp", "request handling failed", err)
            }
        }
    }

    private fun handle(socket: Socket) {
        socket.use { client ->
            val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(' ')
            val method = parts.getOrNull(0).orEmpty()
            val path = parts.getOrNull(1).orEmpty()

            val headers = LinkedHashMap<String, String>()
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                val separator = line.indexOf(':')
                if (separator > 0) {
                    headers[line.substring(0, separator).trim()] =
                        line.substring(separator + 1).trim()
                }
            }

            val contentLength = headers.entries
                .firstOrNull { it.key.equals("Content-Length", ignoreCase = true) }
                ?.value
                ?.toIntOrNull()
                ?: 0
            val body = if (contentLength > 0) {
                val buffer = CharArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val count = reader.read(buffer, read, contentLength - read)
                    if (count < 0) break
                    read += count
                }
                String(buffer, 0, read)
            } else {
                ""
            }

            recorded.add(RecordedHttpRequest(method, path, headers, body))

            val response = script()
            val reason = when (response.statusCode) {
                200 -> "OK"
                401 -> "Unauthorized"
                404 -> "Not Found"
                else -> "Scripted"
            }
            val bodyBytes = response.body.toByteArray(Charsets.UTF_8)
            val writer = OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8)
            writer.write("HTTP/1.1 ${response.statusCode} $reason\r\n")
            writer.write("Content-Type: application/json\r\n")
            writer.write("Content-Length: ${bodyBytes.size}\r\n")
            writer.write("Connection: close\r\n")
            writer.write("\r\n")
            writer.flush()
            client.getOutputStream().write(bodyBytes)
            client.getOutputStream().flush()
        }
    }

    override fun close() {
        closed = true
        runCatching { serverSocket.close() }
        worker.join(2_000)
    }
}
