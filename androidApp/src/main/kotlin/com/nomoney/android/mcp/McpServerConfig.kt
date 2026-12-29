package com.nomoney.android.mcp

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.time.Clock

data class McpAuditEntry(
    val timestampMs: Long,
    val operation: String,
    val status: String,
)

data class McpServerUiState(
    val running: Boolean = false,
    val port: Int = 8765,
    val apiKey: String = "",
    val allowWrites: Boolean = false,
    val auditLog: List<McpAuditEntry> = emptyList(),
    val lastError: String? = null,
)

class McpServerConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("nomoney_mcp_server", Context.MODE_PRIVATE)
    private val random = SecureRandom()

    fun getOrCreateApiKey(): String {
        val existing = prefs.getString(KEY_API_KEY, null)
        if (!existing.isNullOrBlank()) return existing
        return rotateApiKey()
    }

    fun rotateApiKey(): String {
        val bytes = ByteArray(24)
        random.nextBytes(bytes)
        val token = "nm_mcp_" + bytes.joinToString("") { "%02x".format(it) }
        prefs.edit().putString(KEY_API_KEY, token).apply()
        return token
    }

    fun getPort(): Int = prefs.getInt(KEY_PORT, DEFAULT_PORT).coerceIn(1024, 65535)

    fun setPort(port: Int) {
        prefs.edit().putInt(KEY_PORT, port.coerceIn(1024, 65535)).apply()
    }

    fun isAllowWrites(): Boolean = prefs.getBoolean(KEY_ALLOW_WRITES, false)

    fun setAllowWrites(allow: Boolean) {
        prefs.edit().putBoolean(KEY_ALLOW_WRITES, allow).apply()
    }

    companion object {
        const val DEFAULT_PORT = 8765
        private const val KEY_API_KEY = "api_key"
        private const val KEY_PORT = "port"
        private const val KEY_ALLOW_WRITES = "allow_writes"

        fun constantTimeEquals(expected: String, provided: String?): Boolean {
            if (expected.isBlank() || provided.isNullOrBlank()) return false
            return MessageDigest.isEqual(expected.toByteArray(Charsets.UTF_8), provided.toByteArray(Charsets.UTF_8))
        }
    }
}

class McpServerController(
    private val configStore: McpServerConfigStore,
    private val dispatcher: McpToolDispatcher,
) {
    private val _state = MutableStateFlow(
        McpServerUiState(
            running = false,
            port = configStore.getPort(),
            apiKey = configStore.getOrCreateApiKey(),
            allowWrites = configStore.isAllowWrites(),
        ),
    )
    val state: StateFlow<McpServerUiState> = _state.asStateFlow()

    private var server: McpHttpServer? = null

    fun start() {
        if (server?.isRunning == true) return
        val current = _state.value
        val instance = McpHttpServer(
            port = current.port,
            apiKeyProvider = { _state.value.apiKey },
            allowWritesProvider = { _state.value.allowWrites },
            dispatcher = dispatcher,
            onAudit = ::recordAudit,
        )
        runCatching {
            instance.start()
            server = instance
            _state.value = _state.value.copy(running = true, lastError = null)
            recordAudit("server.start", "ok:${instance.boundPort}")
        }.onFailure { err ->
            _state.value = _state.value.copy(running = false, lastError = err.message ?: "No se pudo iniciar el servidor MCP")
            recordAudit("server.start", "error")
        }
    }

    fun stop() {
        server?.stop()
        server = null
        _state.value = _state.value.copy(running = false, lastError = null)
        recordAudit("server.stop", "ok")
    }

    fun setAllowWrites(allow: Boolean) {
        configStore.setAllowWrites(allow)
        _state.value = _state.value.copy(allowWrites = allow)
        recordAudit("config.allow_writes", if (allow) "enabled" else "disabled")
    }

    fun rotateApiKey() {
        val fresh = configStore.rotateApiKey()
        _state.value = _state.value.copy(apiKey = fresh)
        recordAudit("auth.rotate_key", "ok")
    }

    private fun recordAudit(operation: String, status: String) {
        val entry = McpAuditEntry(
            timestampMs = Clock.System.now().toEpochMilliseconds(),
            operation = operation,
            status = status,
        )
        _state.value = _state.value.copy(
            auditLog = (listOf(entry) + _state.value.auditLog).take(30),
        )
    }
}
