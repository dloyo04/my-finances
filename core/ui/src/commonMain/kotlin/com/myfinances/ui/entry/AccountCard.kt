package com.myfinances.ui.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * The icon tile's size and corner radius. Calibration constants, not design
 * tokens — same open question as [com.myfinances.ui.entry.EntryRow]'s own
 * tile, at a deliberately different size/radius pair to match the design's
 * account-card tile.
 */
private val iconTileSize = 32.dp
private val iconTileRadius = 10.dp
private val balanceFontSize = 15.sp
private val labelFontSize = 11.sp

/**
 * A glass account summary card: an icon tile, a muted "provider · currency"
 * [label], and a bold mono [balance] (e.g. "₮ 1,240.50", already formatted
 * with its currency symbol — same "caller formats" split as
 * [com.myfinances.ui.amount.AmountDisplay] and [com.myfinances.ui.entry.EntryRow]).
 *
 * Unlike every other surface-bearing component in this package
 * ([com.myfinances.ui.button.BiyuyoButton], [com.myfinances.ui.badge.StatusBadge],
 * [com.myfinances.ui.chip.Chip]), which all default to the deliberately
 * opaque [SolidSurfaceStyle], [style] here defaults to the ambient
 * [LocalSurfaceStyle] instead. That asymmetry is the point: those components
 * are calls to action or high-contrast status indicators, so they must read
 * as opaque regardless of the screen's ambient tier — but an account card is
 * a passive summary panel, and the design renders it floating as glass over
 * the mesh-gradient background. It should follow whatever tier the
 * surrounding screen picked (`BiyuyoTheme(surfaceStyle = ...)`), not force
 * its own opaque exception. A caller that explicitly wants a solid card
 * passes `style = SolidSurfaceStyle`.
 */
@Composable
fun AccountCard(
    icon: @Composable () -> Unit,
    label: String,
    balance: String,
    onClick: (() -> Unit)? = null,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val radii = BiyuyoTheme.radii
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = RoundedCornerShape(radii.accountCard)
    val labelStyle = typography.body.copy(fontSize = labelFontSize, color = colors.onSurface3)
    val balanceStyle = typography.display.copy(
        fontSize = balanceFontSize,
        fontWeight = FontWeight.Bold,
        color = colors.onSurface,
    )

    var cardModifier = modifier.then(style.surfaceModifier(shape, SurfaceRole.Card))
    if (onClick != null) {
        cardModifier = cardModifier.clickable(onClick = onClick)
    }
    cardModifier = cardModifier.padding(spacing.md)

    Row(
        modifier = cardModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(iconTileSize)
                .background(colors.surfaceVariant, RoundedCornerShape(iconTileRadius)),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }

        Column(modifier = Modifier.weight(1f)) {
            BasicText(text = label, style = labelStyle)
            BasicText(text = balance, style = balanceStyle)
        }
    }
}

@Preview
@Composable
private fun AccountCardGlassLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        AccountCard(
            icon = { BasicText(text = "₮", style = BiyuyoTheme.typography.body) },
            label = "Binance · USDT",
            balance = "₮ 1,240.50",
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun AccountCardGlassDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        AccountCard(
            icon = { BasicText(text = "₮", style = BiyuyoTheme.typography.body) },
            label = "Binance · USDT",
            balance = "₮ 1,240.50",
            onClick = {},
        )
    }
}

/**
 * Proves `style` actually switches the fill tier, mirroring
 * `ChipGlassStyledPreview` in [com.myfinances.ui.chip.Chip] — except in
 * reverse, since [AccountCard]'s own default is already the ambient tier.
 */
@Preview
@Composable
private fun AccountCardSolidStyledPreview() {
    BiyuyoTheme(darkTheme = false) {
        AccountCard(
            icon = { BasicText(text = "₮", style = BiyuyoTheme.typography.body) },
            label = "Binance · USDT",
            balance = "₮ 1,240.50",
            style = SolidSurfaceStyle,
        )
    }
}
