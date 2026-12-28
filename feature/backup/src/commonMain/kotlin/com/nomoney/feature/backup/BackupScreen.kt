package com.nomoney.feature.backup

import com.nomoney.ui.loading.MatrixLoading
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.CloudArrowDown
import com.adamglin.phosphoricons.regular.CloudArrowUp
import androidx.compose.foundation.layout.PaddingValues
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ui.button.DestructiveButton
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.button.PrimaryCtaButton
import com.nomoney.ui.card.GroupedCard
import com.nomoney.ui.icon.NoMoneyIcon
import org.koin.compose.viewmodel.koinViewModel

private val backCircleSize: Dp = 38.dp

@Composable
fun BackupRoute(
    onRequestExport: (onJsonTargetReady: ((String) -> Boolean) -> Unit) -> Unit,
    onRequestCsvExport: (onCsvTargetReady: ((String) -> Boolean) -> Unit) -> Unit,
    onRequestImport: (onJsonLoaded: (String, Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BackupViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackupScreen(
        state = state,
        onExportClick = {
            onRequestExport { writer -> viewModel.exportBackup(writer) }
        },
        onExportCsvClick = {
            onRequestCsvExport { writer -> viewModel.exportCsv(writer) }
        },
        onImportClick = {
            onRequestImport { json, confirmed -> viewModel.restoreBackup(json, confirmed) }
        },
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun BackupScreen(
    state: BackupUiState,
    onExportClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onImportClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semanticColors = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xl),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Box(
                modifier = Modifier
                    .size(backCircleSize)
                    .clip(CircleShape)
                    .then(style.surfaceModifier(CircleShape, SurfaceRole.Button, tint = colors.surfaceVariant))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.ArrowLeft,
                    contentDescription = "Volver",
                    tint = colors.onSurface,
                    size = 18.dp,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                BasicText(
                    text = "BACKUP LOCAL",
                    style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                )
            }
        }

        if (state.isBusy) MatrixLoading("PROCESANDO ARCHIVO", Modifier.fillMaxWidth())

        GroupedCard(
            contentPadding = PaddingValues(spacing.xl),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
                BasicText(
                    text = "RESPALDO PORTABLE · JSON",
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
                BasicText(
                    text = "Exporta todas tus cuentas, movimientos y categorías en un archivo JSON local. Al restaurar se reemplaza el estado actual; si ocurre un error, algunos datos podrían quedar restaurados y otros no.",
                    style = typography.body.copy(color = colors.onSurface),
                )

                PrimaryCtaButton(
                    label = if (state.isBusy) "PROCESANDO..." else "EXPORTAR RESPALDO JSON",
                    leadingIcon = PhosphorIcons.Regular.CloudArrowUp,
                    enabled = !state.isBusy,
                    onClick = onExportClick,
                    modifier = Modifier.fillMaxWidth(),
                )

                DestructiveButton(
                    label = "RESTAURAR DESDE ARCHIVO",
                    leadingIcon = PhosphorIcons.Regular.CloudArrowDown,
                    enabled = !state.isBusy,
                    onClick = onImportClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        GroupedCard(
            contentPadding = PaddingValues(spacing.xl),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
                BasicText(
                    text = "EXPORTACIÓN · CSV",
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
                BasicText(
                    text = "Exporta todos los movimientos activos en formato CSV compatible con hojas de cálculo.",
                    style = typography.body.copy(color = colors.onSurface),
                )

                FilledButton(
                    label = "EXPORTAR MOVIMIENTOS CSV",
                    leadingIcon = PhosphorIcons.Regular.CloudArrowUp,
                    enabled = !state.isBusy,
                    onClick = onExportCsvClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        val banner = state.errorMessage ?: state.statusMessage
        if (banner != null) {
            val isError = state.errorMessage != null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isError) (semanticColors.expense.bg ?: colors.primarySoft) else colors.surface3,
                        NoMoneyTheme.shapes.pill,
                    )
                    .padding(horizontal = spacing.lg, vertical = spacing.sm),
            ) {
                BasicText(
                    text = banner.uppercase(),
                    style = typography.monoLabel.copy(
                        color = if (isError) semanticColors.expense.fg else colors.onSurface,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(dockClearance + spacing.lg))
    }
}
