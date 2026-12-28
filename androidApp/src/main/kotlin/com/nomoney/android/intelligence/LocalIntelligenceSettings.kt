package com.nomoney.android.intelligence

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.button.OutlinedButton
import com.nomoney.ui.button.TextButton
import com.nomoney.ui.button.TonalButton
import com.nomoney.ui.card.GroupedCard
import com.nomoney.ui.form.FormSectionLabel
import com.nomoney.ui.loading.MatrixLoading
import com.nomoney.ui.loading.MatrixProgress
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Settings entry point for choosing an optional, verified local model. */
@Composable
internal fun LocalIntelligenceSettings(manager: LocalIntelligenceManager) {
    val state by manager.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var installJob by remember { mutableStateOf<Job?>(null) }
    var probeRunning by remember { mutableStateOf(false) }
    var probeResult by remember { mutableStateOf<String?>(null) }
    var pendingImport by rememberSaveable { mutableStateOf<String?>(null) }
    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val artifact = ModelArtifact.entries.firstOrNull { it.name == pendingImport }
        pendingImport = null
        if (uri != null && artifact != null) {
            installJob = scope.launch { manager.importFile(artifact, uri) }
        }
    }

    LaunchedEffect(manager) { manager.refresh() }

    LocalIntelligencePanel(
        state = state,
        probeRunning = probeRunning,
        probeResult = probeResult,
        onProbe = {
            scope.launch {
                probeRunning = true
                probeResult = null
                try { probeResult = manager.probe() } finally { probeRunning = false }
            }
        },
        onSelect = { probeResult = null; scope.launch { manager.select(it) } },
        onDownload = { artifact -> installJob = scope.launch { manager.download(artifact) } },
        onImport = { artifact ->
            pendingImport = artifact.name
            importFile.launch(arrayOf("application/octet-stream", "*/*"))
        },
        onLearnMore = { artifact -> runCatching { uriHandler.openUri(artifact.modelCard) } },
        onRemove = { artifact -> scope.launch { manager.remove(artifact) } },
        onCancel = { installJob?.cancel() },
    )
}

@Composable
private fun LocalIntelligencePanel(
    state: LocalIntelligenceState,
    probeRunning: Boolean,
    probeResult: String?,
    onProbe: () -> Unit,
    onSelect: (ModelArtifact?) -> Unit,
    onDownload: (ModelArtifact) -> Unit,
    onImport: (ModelArtifact) -> Unit,
    onLearnMore: (ModelArtifact) -> Unit,
    onRemove: (ModelArtifact) -> Unit,
    onCancel: () -> Unit,
) {
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        FormSectionLabel("INTELIGENCIA LOCAL")
        GroupedCard {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                BasicText(
                    text = state.active?.let { "Activo: ${it.label}" } ?: "Desactivada · registro sin IA",
                    style = typography.body.copy(color = colors.onSurface),
                )
                BasicText(
                    text = "Opcional. Procesa dictados y sugiere categorías en tu teléfono. No envía movimientos, cuentas ni textos a un servidor; siempre revisas los borradores.",
                    style = typography.caption.copy(color = colors.onSurface3),
                )
                if (state.active != null) {
                    TonalButton(
                        if (probeRunning) "Probando modelo…" else "Probar con un gasto ficticio",
                        onClick = onProbe, enabled = !state.busy && !probeRunning, modifier = Modifier.fillMaxWidth(),
                    )
                    if (probeRunning) MatrixLoading("PROBANDO MODELO", Modifier.fillMaxWidth())
                    probeResult?.let { BasicText(it, style = typography.caption.copy(color = colors.onSurface3)) }
                    OutlinedButton("Desactivar IA", onClick = { onSelect(null) }, enabled = !state.busy && !probeRunning, modifier = Modifier.fillMaxWidth())
                }
                AnimatedVisibility(
                    visible = state.problem != null,
                    enter = fadeIn(tween(motion.quick, easing = motion.enter)),
                    exit = fadeOut(tween(motion.quick, easing = motion.exit)),
                ) {
                    BasicText(state.problem.orEmpty(), style = typography.caption.copy(color = colors.onSurface))
                }
            }
        }
        ModelArtifact.entries.forEach { artifact ->
            GroupedCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    BasicText("${artifact.label} · ${artifact.sizeLabel}", style = typography.body.copy(color = colors.onSurface))
                    BasicText(
                        text = when {
                            artifact == state.active -> "Modelo activo"
                            artifact !in state.supported -> "Memoria o arquitectura insuficiente para este modelo"
                            artifact in state.installed -> "Instalado y verificado"
                            artifact !in state.installable -> "Almacenamiento libre insuficiente"
                            else -> "Sin instalar"
                        },
                        style = typography.caption.copy(color = colors.onSurface3),
                    )
                    TextButton("Ver modelo y licencia", { onLearnMore(artifact) }, modifier = Modifier.fillMaxWidth())
                    if (state.installing == artifact) {
                        MatrixProgress(state.progress / 100f, label = "Instalando ${artifact.label}")
                        BasicText(
                            if (state.progress == 100) "100 % · Verificando archivo…" else "${state.progress} % · Mantén esta pantalla abierta.",
                            style = typography.caption.copy(color = colors.onSurface3),
                        )
                        OutlinedButton("Cancelar", onClick = onCancel, modifier = Modifier.fillMaxWidth())
                    } else if (artifact in state.installed) {
                        if (artifact != state.active) {
                            FilledButton("Activar", { onSelect(artifact) }, enabled = !state.busy && !probeRunning && artifact in state.supported, modifier = Modifier.fillMaxWidth())
                        }
                        TextButton("Eliminar archivo", { onRemove(artifact) }, tint = NoMoneyTheme.semanticColors.destructive.fg, enabled = !state.busy && !probeRunning, modifier = Modifier.fillMaxWidth())
                    } else {
                        FilledButton(
                            "Descargar ${artifact.sizeLabel}",
                            { onDownload(artifact) },
                            enabled = !state.busy && !probeRunning && artifact in state.installable,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            "Importar archivo .litertlm",
                            { onImport(artifact) },
                            enabled = !state.busy && !probeRunning && artifact in state.installable,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        BasicText(
                            "Descarga solo los pesos públicos. Se recomienda Wi-Fi; puedes cancelar o importar desde Archivos.",
                            style = typography.caption.copy(color = colors.onSurface3),
                        )
                    }
                }
            }
        }
    }
}
