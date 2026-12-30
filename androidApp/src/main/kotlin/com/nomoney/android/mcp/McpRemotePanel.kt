package com.nomoney.android.mcp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.button.TonalButton
import com.nomoney.ui.field.NoMoneyTextField
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

@Composable
internal fun McpRemotePanel() {
    val client = remember { McpRemoteClient(GlobalContext.get().get()) }
    val context = LocalContext.current.applicationContext
    val credentialStore = remember(context) { McpSitesCredentialStore(context) }
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var saved by remember { mutableStateOf<McpSitesCredentials?>(null) }
    var loading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(true) }
    var confirmForget by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    var bearer by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Desconectado") }
    var task by remember { mutableStateOf<Job?>(null) }
    var running by remember { mutableStateOf(false) }

    fun clearInputs() {
        url = ""
        bearer = ""
        key = ""
    }

    LaunchedEffect(credentialStore) {
        try {
            saved = withContext(Dispatchers.IO) { credentialStore.load() }
            editing = saved == null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            loadFailed = true
            status = "No se pudieron abrir las credenciales guardadas. Olvídalas y vuelve a vincular."
        } finally {
            loading = false
        }
    }

    fun stop() {
        task?.cancel()
        clearInputs()
        editing = saved == null
        confirmForget = false
        status = "Desconectado"
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) stop()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); stop() }
    }

    fun start(demo: Boolean) {
        if (running || loading || confirmForget || loadFailed) return
        val needsSave = editing
        val target = try {
            if (needsSave) McpSitesCredentials.create(url, bearer, key) else requireNotNull(saved)
        } catch (_: IllegalArgumentException) {
            status = "Revisa la URL de Sites y las credenciales"
            return
        }
        running = true
        task = scope.launch {
            try {
                if (needsSave) {
                    loading = true
                    try {
                        withContext(Dispatchers.IO) { credentialStore.save(target) }
                        saved = target
                        editing = false
                        clearInputs()
                    } finally {
                        loading = false
                    }
                }
                // A saved configuration never starts a session without this explicit user action.
                client.connect(target.origin, target.bearer, target.deviceKey, demo) { status = it }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                status = "No se pudo guardar o conectar. Revisa la configuración y vuelve a intentar."
            } finally {
                running = false
            }
        }
    }

    fun forget() {
        if (!confirmForget || running || loading) return
        confirmForget = false
        loading = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { credentialStore.forget() }
                saved = null
                loadFailed = false
                editing = true
                clearInputs()
                status = "Credenciales olvidadas"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                saved = null
                loadFailed = true
                editing = true
                clearInputs()
                status = "No se pudo olvidar por completo. Vuelve a intentarlo."
            } finally {
                loading = false
            }
        }
    }

    val theme = NoMoneyTheme
    Column(verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        BasicText("MCP REMOTO · SITES", style = theme.typography.monoLabel.copy(color = theme.colors.onSurfaceVariant))
        BasicText("Sesión de solo lectura, hasta 15 minutos. Mantén visible este panel. Las consultas autorizadas viajan a Sites y ChatGPT.", style = theme.typography.caption.copy(color = theme.colors.onSurfaceVariant))
        BasicText(status, style = theme.typography.body.copy(color = theme.colors.onSurface))
        if (running) {
            TonalButton(label = "Detener sesión", onClick = ::stop, modifier = Modifier.fillMaxWidth())
        } else if (loading) {
            BasicText("Cargando configuración…", style = theme.typography.caption.copy(color = theme.colors.onSurfaceVariant))
        } else {
            if (!loadFailed) {
                if (editing) {
                    NoMoneyTextField(url, { url = it }, "URL del Site privado")
                    NoMoneyTextField(bearer, { bearer = it }, "Credencial de servicio Sites", keyboardType = KeyboardType.Password, visualTransformation = PasswordVisualTransformation())
                    NoMoneyTextField(key, { key = it }, "Clave del dispositivo", keyboardType = KeyboardType.Password, visualTransformation = PasswordVisualTransformation())
                    BasicText("Al conectar, la configuración se guardará cifrada solo en este teléfono.", style = theme.typography.caption.copy(color = theme.colors.onSurfaceVariant))
                    if (saved != null) {
                        TonalButton(label = "Usar guardadas", onClick = { clearInputs(); editing = false }, modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    BasicText("Credenciales guardadas y cifradas", style = theme.typography.body.copy(color = theme.colors.onSurface))
                    BasicText(saved?.origin.orEmpty(), style = theme.typography.caption.copy(color = theme.colors.onSurfaceVariant))
                    TonalButton(label = "Cambiar credenciales", onClick = { clearInputs(); editing = true }, enabled = !confirmForget, modifier = Modifier.fillMaxWidth())
                }
                val ready = !confirmForget && if (editing) url.isNotBlank() && bearer.isNotBlank() && key.length >= 32 else saved != null
                FilledButton(label = "Conectar demo (datos ficticios)", onClick = { start(true) }, enabled = ready, modifier = Modifier.fillMaxWidth())
                TonalButton(label = "Autorizar lectura del perfil activo", onClick = { start(false) }, enabled = ready, modifier = Modifier.fillMaxWidth())
            }
            if (saved != null || loadFailed) {
                if (confirmForget) {
                    BasicText("Esto elimina solo la vinculación guardada del teléfono, no tus movimientos.", style = theme.typography.caption.copy(color = theme.colors.onSurfaceVariant))
                    FilledButton(label = "Confirmar olvidar", onClick = ::forget, modifier = Modifier.fillMaxWidth())
                    TonalButton(label = "Cancelar", onClick = { confirmForget = false }, modifier = Modifier.fillMaxWidth())
                } else {
                    TonalButton(label = "Olvidar credenciales", onClick = { confirmForget = true }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
