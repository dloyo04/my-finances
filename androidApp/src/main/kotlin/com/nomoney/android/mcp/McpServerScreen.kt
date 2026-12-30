package com.nomoney.android.mcp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretLeft
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.ui.button.CompactActionButton
import com.nomoney.ui.button.DestructiveButton
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.button.TonalButton
import com.nomoney.ui.icon.NoMoneyIcon

@Composable
fun McpServerScreen(
    controller: McpServerController,
    onCopyText: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = spacing.xl,
            end = spacing.xl,
            top = spacing.lg,
            bottom = dockClearance + spacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.CaretLeft,
                        contentDescription = "Volver",
                        tint = colors.onSurface,
                        size = 18.dp,
                    )
                }
                Column {
                    BasicText(
                        text = "SERVIDOR MCP",
                        style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                    )
                    BasicText(
                        text = if (state.running) "ACTIVO · PUERTO ${state.port}" else "DETENIDO · ACCESO REVOCABLE",
                        style = typography.monoLabel.copy(color = if (state.running) colors.primary else colors.onSurfaceVariant),
                    )
                }
            }
        }

        item(key = "controls") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.card)
                    .background(colors.surface.copy(alpha = 0.45f))
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                BasicText(
                    text = "Conecta clientes MCP remotos o de terminal mediante Streamable HTTP (POST /mcp) con Bearer API key.",
                    style = typography.body.copy(color = colors.onSurface),
                )
                if (state.lastError != null) {
                    BasicText(
                        text = state.lastError!!,
                        style = typography.caption.copy(color = colors.primary),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    if (state.running) {
                        DestructiveButton(
                            label = "Detener",
                            onClick = controller::stop,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        FilledButton(
                            label = "Iniciar MCP",
                            onClick = controller::start,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    TonalButton(
                        label = if (state.allowWrites) "Lectura + Escritura" else "Solo lectura",
                        onClick = { controller.setAllowWrites(!state.allowWrites) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "sites-remote") { McpRemotePanel() }

        item(key = "credentials") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.card)
                    .background(colors.surface.copy(alpha = 0.45f))
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                BasicText(
                    text = "API KEY",
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
                BasicText(
                    text = state.apiKey.take(12) + "••••••••••••",
                    style = typography.bodyStrong.copy(color = colors.onSurface),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    CompactActionButton(
                        label = "Copiar API key",
                        onClick = { onCopyText(state.apiKey) },
                    )
                    CompactActionButton(
                        label = "Revocar y regenerar",
                        onClick = controller::rotateApiKey,
                    )
                }
            }
        }

        if (state.auditLog.isNotEmpty()) {
            item(key = "audit_header") {
                BasicText(
                    text = "AUDITORÍA RECIENTE",
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
            }
            items(state.auditLog, key = { "${it.timestampMs}-${it.operation}-${it.status}" }) { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BasicText(
                        text = entry.operation,
                        style = typography.body.copy(color = colors.onSurface),
                    )
                    BasicText(
                        text = entry.status.uppercase(),
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                }
            }
        }
    }
}
