package com.nomoney.android.mcp

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import java.net.Socket

/**
 * Lightweight Streamable HTTP MCP server (`POST /mcp`, `GET /health`) protected by a revocable API key.
 * Runs only when explicitly started by the user and stops cleanly on disconnect.
 */
class McpHttpServer(
    private val port: Int,
    private val apiKeyProvider: () -> String,
    private val allowWritesProvider: () -> Boolean,
    private val dispatcher: McpToolDispatcher,
    private val onAudit: (operation: String, status: String) -> Unit = { _, _ -> },
) {
    private var serverSocket: ServerSocket? = null
    private var scope: CoroutineScope? = null

    val isRunning: Boolean get() = serverSocket?.isClosed == false
    val boundPort: Int get() = serverSocket?.localPort ?: port

    fun start() {
        if (isRunning) return
        val socket = ServerSocket(port)
        serverSocket = socket
        val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = serverScope
        serverScope.launch {
            while (isActive && !socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                serverScope.launch {
                    try {
                        handleClient(client)
                    } catch (_: Throwable) {
                        runCatching {
                            writeResponse(client, 500, "Internal Server Error", """{"error":"internal_error"}""")
                        }
                    }
                }
            }
        }
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        scope?.cancel()
        scope = null
    }

    private suspend fun handleClient(socket: Socket) {
        socket.use { client ->
            client.soTimeout = 10_000
            val input = BufferedInputStream(client.getInputStream())
            val headerBytes = readUntilHeaderEnd(input) ?: return
            val headerText = headerBytes.toString(Charsets.UTF_8)
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull().orEmpty().split(" ")
            if (requestLine.size < 2) {
                writeResponse(client, 400, "Bad Request", """{"error":"bad_request"}""")
                return
            }
            val method = requestLine[0].uppercase()
            val path = requestLine[1].substringBefore("?")
            val headers = lines.drop(1)
                .mapNotNull { line ->
                    val idx = line.indexOf(':')
                    if (idx <= 0) null else line.substring(0, idx).trim().lowercase() to line.substring(idx + 1).trim()
                }
                .toMap()

            if (method == "GET" && path == "/health") {
                writeResponse(client, 200, "OK", """{"status":"ok","service":"nomoney-mcp"}""")
                return
            }

            val bearer = headers["authorization"]
                ?.takeIf { it.startsWith("Bearer ", ignoreCase = true) }
                ?.substring(7)
                ?.trim()
            val providedKey = bearer ?: headers["x-api-key"]
            if (!McpServerConfigStore.constantTimeEquals(apiKeyProvider(), providedKey)) {
                onAudit("http.$path", "unauthorized")
                writeResponse(client, 401, "Unauthorized", """{"error":"unauthorized"}""")
                return
            }

            if (method != "POST" || path != "/mcp") {
                writeResponse(client, 404, "Not Found", """{"error":"not_found"}""")
                return
            }

            val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 512 * 1024) ?: 0
            val bodyBytes = ByteArray(contentLength)
            var read = 0
            while (read < contentLength) {
                val n = input.read(bodyBytes, read, contentLength - read)
                if (n <= 0) break
                read += n
            }
            val responseJson = dispatcher.handleJsonRpc(
                body = bodyBytes.decodeToString(0, read),
                allowWrites = allowWritesProvider(),
                onAudit = onAudit,
            )
            writeResponse(client, 200, "OK", responseJson)
        }
    }

    private fun readUntilHeaderEnd(input: BufferedInputStream): ByteArray? {
        val out = ByteArrayOutputStream()
        var matched = 0
        val marker = byteArrayOf('\r'.code.toByte(), '\n'.code.toByte(), '\r'.code.toByte(), '\n'.code.toByte())
        while (out.size() < 32 * 1024) {
            val b = input.read()
            if (b == -1) return null
            out.write(b)
            matched = if (b.toByte() == marker[matched]) matched + 1 else if (b.toByte() == marker[0]) 1 else 0
            if (matched == marker.size) return out.toByteArray()
        }
        return null
    }

    private fun writeResponse(socket: Socket, status: Int, reason: String, jsonBody: String) {
        val bodyBytes = jsonBody.toByteArray(Charsets.UTF_8)
        val header = buildString {
            append("HTTP/1.1 $status $reason\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.UTF_8)
        val out = socket.getOutputStream()
        out.write(header)
        out.write(bodyBytes)
        out.flush()
    }
}
