package com.myfinances.ui.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
 * The icon tile's size. A calibration constant, not a design token — same open
 * question as [com.myfinances.ui.entry.EntryRow]'s own tile, at a deliberately
 * different size to match the design's account-card tile. Its corner radius is
 * no longer a local constant: both tiles now share
 * [com.myfinances.designsystem.shape.BiyuyoShapes.iconTile].
 */
private val iconTileSize = 32.dp
/**
 * The card balance's size. A calibration, not a token: it brings `display` —
 * the 42sp hero style built on JetBrains Mono for tabular figures — down to
 * something that fits beside a 32dp icon tile, while keeping the mono family so
 * digits stay column-aligned against the other cards in a list.
 *
 * It coincides with `typography.body`'s 15sp, which is not the reason for the
 * value: `body` is Hanken at Medium weight and would lose the tabular figures
 * that are the whole point of using `display` here.
 */
private val balanceFontSize = 15.sp

/**
 * A glass account summary card: an icon tile, a muted "provider · currency"
 * [label], and a bold mono [balance] (e.g. "₮ 1,240.50", already formatted
 * with its currency symbol — same "caller formats" split as
 * [com.myfinances.ui.amount.AmountDisplay] and [com.myfinances.ui.entry.EntryRow]).
 *
 * [style] follows the ambient [LocalSurfaceStyle], as every surface-bearing
 * component in this package now does: a screen sets its tier once through
 * `BiyuyoTheme(surfaceStyle = ...)` and the kit follows, instead of each call
 * site threading the same value through. An account card is the clearest case
 * for it — a passive summary panel that the design renders floating as glass
 * over the mesh-gradient background. A caller that explicitly wants a solid
 * card passes `style = SolidSurfaceStyle`.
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
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = BiyuyoTheme.shapes.accountCard
    val labelStyle = typography.caption.copy(color = colors.onSurface3)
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
                .background(colors.surfaceVariant, BiyuyoTheme.shapes.iconTile),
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
 * Proves `style` still overrides the ambient tier, in reverse of
 * `ChipGlassStyledPreview` in [com.myfinances.ui.chip.Chip]: that one opts a
 * component INTO glass, this one opts a card back OUT to solid.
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
