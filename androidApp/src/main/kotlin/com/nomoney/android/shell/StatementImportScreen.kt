package com.nomoney.android.shell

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretLeft
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ui.icon.NoMoneyIcon

private val statementHeaderDiscSize = 40.dp
private val statementDotSize = 6.dp

/** Dedicated screen for importing bank statements (CSV, PDF or screenshot) into reviewable drafts. */
@Composable
fun StatementImportScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = NoMoneyTheme.colors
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
                    .size(statementHeaderDiscSize)
                    .then(style.surfaceModifier(CircleShape, SurfaceRole.Card))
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Box(modifier = Modifier.size(statementDotSize).background(colors.primary, CircleShape))
                BasicText(
                    text = "IMPORTAR ESTADOS",
                    style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                )
            }
        }

        content()

        Spacer(Modifier.height(dockClearance + spacing.xl))
    }
}
