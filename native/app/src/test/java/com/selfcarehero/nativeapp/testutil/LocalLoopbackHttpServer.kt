package com.selfcarehero.nativeapp.testutil

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.Closeable
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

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
 * In-process 127.0.0.1 HTTP server for deterministic end-to-end transport & OAuth tests
 * without external network dependencies.
 */
class LocalLoopbackHttpServer(
    handler: (RecordedHttpRequest) -> ScriptedHttpResponse
) : Closeable {

    val recordedRequests = CopyOnWriteArrayList<RecordedHttpRequest>()
    private val executor = Executors.newCachedThreadPool()
    private val server: HttpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        executor = this@LocalLoopbackHttpServer.executor
        createContext("/") { exchange: HttpExchange ->
            val requestBody = exchange.requestBody.use { it.readBytes().toString(StandardCharsets.UTF_8) }
            val hdrs = linkedMapOf<String, List<String>>()
            exchange.requestHeaders.forEach { (k, v) ->
                if (k != null && v != null) hdrs[k] = v.toList()
            }
            val recorded = RecordedHttpRequest(
                method = exchange.requestMethod,
                path = exchange.requestURI.path ?: "/",
                query = exchange.requestURI.rawQuery,
                headers = hdrs,
                body = requestBody
            )
            recordedRequests += recorded
            val reply = runCatching { handler(recorded) }.getOrElse { err ->
                ScriptedHttpResponse(500, """{"error":"${err.message ?: "handler_error"}"}""")
            }
            reply.headers.forEach { (k, v) ->
                exchange.responseHeaders.set(k, v)
            }
            val outBytes = reply.body.toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(reply.statusCode, outBytes.size.toLong())
            exchange.responseBody.use { os -> os.write(outBytes) }
        }
        start()
    }

    val port: Int get() = server.address.port
    val baseUrl: String get() = "http://127.0.0.1:$port"

    override fun close() {
        runCatching { server.stop(0) }
        runCatching { executor.shutdownNow() }
    }
}
