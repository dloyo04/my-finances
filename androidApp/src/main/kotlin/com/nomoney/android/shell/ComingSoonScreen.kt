package com.nomoney.android.shell

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.emptyStateIconSize
import com.nomoney.ui.icon.NoMoneyIcon

/**
 * Every human-facing string [ComingSoonScreen] renders, same one-object shape
 * `DashboardLabels`/`TransactionsListLabels` already use in `feature/ledger`.
 */
object ComingSoonLabels {
    const val BACK_CONTENT_DESCRIPTION = "Volver"
    const val MESSAGE = "Esta sección estará disponible próximamente."
}

/**
 * A dumb placeholder for a destination the shell links to but has not built
 * yet — the Más sheet's tiles besides Configuración route here until each one
 * gets its own screen. No ViewModel, no navigation dependency: the caller
 * supplies [title], the destination's own [icon], and [onBack].
 *
 * The top bar mirrors `feature/ledger`'s `TransactionDetailScreen` top-bar
 * shape (a leading back arrow, then the title) rather than introducing a new
 * one — this screen is pushed the same way that one is.
 */
@Composable
fun ComingSoonScreen(
    title: String,
    icon: ImageVector,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing

    Column(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.xl, vertical = spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            NoMoneyIcon(
                icon = PhosphorIcons.Regular.ArrowLeft,
                contentDescription = ComingSoonLabels.BACK_CONTENT_DESCRIPTION,
                tint = colors.onSurface,
                modifier = Modifier.clickable(onClick = onBack),
            )
            BasicText(
                text = title,
                style = typography.title.copy(color = colors.onSurface),
            )
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NoMoneyIcon(
                icon = icon,
                contentDescription = null,
                tint = colors.primary,
                size = emptyStateIconSize,
            )
            BasicText(
                text = ComingSoonLabels.MESSAGE,
                style = typography.body.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center),
            )
        }
    }
}
