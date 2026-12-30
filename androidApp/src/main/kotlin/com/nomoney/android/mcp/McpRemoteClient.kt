package com.nomoney.android.mcp

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.UUID

/** Outbound-only, foreground session. Credentials are never persisted or logged. */
internal class McpRemoteClient(private val dispatcher: McpToolDispatcher) {
    suspend fun connect(
        site: String,
        siteBearer: String,
        deviceKey: String,
        demo: Boolean,
        onStatus: (String) -> Unit,
    ) {
        val origin = validateOrigin(site)
        require(siteBearer.isNotBlank() && deviceKey.length >= 32)
        val profile = if (demo) null else requireNotNull(dispatcher.remoteProfileId()) {
            "Selecciona un perfil específico"
        }
        val session = UUID.randomUUID().toString()
        val http = HttpClient(OkHttp) {
            followRedirects = false
            expectSuccess = false
            install(HttpTimeout) {
                connectTimeoutMillis = 4000
                requestTimeoutMillis = 4000
                socketTimeoutMillis = 4000
            }
        }
        suspend fun post(path: String, payload: JSONObject): JSONObject {
            payload.put("session", session)
            val response = http.post(origin + path) {
                contentType(ContentType.Application.Json)
                header("OAI-Sites-Authorization", "Bearer $siteBearer")
                header("X-NoMoney-Device-Key", deviceKey)
                setBody(payload.toString())
            }
            check(response.status.value in 200..299) { "Puente no disponible (${response.status.value})" }
            return JSONObject(response.bodyAsText())
        }
        var started = false
        try {
            onStatus("Conectando…")
            post("/device/start", JSONObject())
            started = true
            withTimeoutOrNull(900_000) {
                while (true) {
                    check(demo || dispatcher.remoteProfileId() == profile) { "Cambió el perfil" }
                    val reply = post("/device/poll", JSONObject())
                    onStatus(if (demo) "Conectado · demo" else "Conectado · solo lectura")
                    val request = reply.optJSONObject("request")
                    if (request != null) {
                        val tool = request.getString("tool")
                        val result = if (demo) demoResult(tool) else dispatcher.remoteRead(requireNotNull(profile), tool)
                        check(demo || dispatcher.remoteProfileId() == profile) { "Cambió el perfil" }
                        post("/device/result", JSONObject().put("id", request.getString("id")).put("result", result))
                    }
                    delay(750)
                }
            }
            onStatus("Sesión finalizada")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            onStatus("Conexión interrumpida · vuelve a iniciar")
        } finally {
            if (started) withContext(NonCancellable) {
                withTimeoutOrNull(2000) { runCatching { post("/device/stop", JSONObject()) } }
            }
            http.close()
        }
    }

    companion object {
        internal fun validateOrigin(raw: String): String {
            val uri = runCatching { URI(raw.trim()) }.getOrElse { throw IllegalArgumentException("Invalid Site URL") }
            val host = uri.host?.lowercase()
            require(uri.scheme == "https" && host != null && host.endsWith(".chatgpt.site"))
            require(uri.userInfo == null && uri.port == -1 && uri.query == null && uri.fragment == null)
            require(uri.path.isNullOrEmpty() || uri.path == "/")
            return "https://$host"
        }

        internal fun demoResult(tool: String): JSONObject {
            val account = JSONObject().put("accountId", "demo").put("accountName", "Cuenta ficticia")
                .put("amount", "123.45").put("currency", "USD")
            val payload = when (tool) {
                "get_balances" -> JSONObject().put("balances", JSONArray().put(account))
                "list_accounts" -> JSONObject().put("accounts", JSONArray().put(account))
                else -> error("Unsupported tool")
            }.put("demo", true)
            return JSONObject().put("content", JSONArray().put(JSONObject().put("type", "text").put("text", payload.toString())))
                .put("structuredContent", payload)
        }
    }
}
