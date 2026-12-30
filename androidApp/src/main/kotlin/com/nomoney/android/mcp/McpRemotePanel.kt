package com.nomoney.android.mcp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.button.TonalButton
import com.nomoney.ui.field.NoMoneyTextField
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

@Composable
internal fun McpRemotePanel() {
    val client = remember { McpRemoteClient(GlobalContext.get().get()) }
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var url by remember { mutableStateOf("") }
    var bearer by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Desconectado") }
    var task by remember { mutableStateOf<Job?>(null) }
    var running by remember { mutableStateOf(false) }
    fun stop() {
        task?.cancel()
        bearer = ""
        key = ""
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
        if (running) return
        val target = url
        val service = bearer
        val device = key
        bearer = ""
        key = ""
        running = true
        task = scope.launch {
            try {
                client.connect(target, service, device, demo) { status = it }
            } catch (e: IllegalArgumentException) {
                status = "Selecciona un perfil y revisa URL y credenciales"
            } finally {
                running = false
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
        } else {
            NoMoneyTextField(url, { url = it }, "URL del Site privado")
            NoMoneyTextField(bearer, { bearer = it }, "Credencial de servicio Sites", keyboardType = KeyboardType.Password, visualTransformation = PasswordVisualTransformation())
            NoMoneyTextField(key, { key = it }, "Clave del dispositivo", keyboardType = KeyboardType.Password, visualTransformation = PasswordVisualTransformation())
            val ready = url.isNotBlank() && bearer.isNotBlank() && key.length >= 32
            FilledButton(label = "Conectar demo (datos ficticios)", onClick = { start(true) }, enabled = ready, modifier = Modifier.fillMaxWidth())
            TonalButton(label = "Autorizar lectura del perfil activo", onClick = { start(false) }, enabled = ready, modifier = Modifier.fillMaxWidth())
        }
    }
}
