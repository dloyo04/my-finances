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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myfinances.designsystem.BiyuyoTheme
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * The icon tile's size and corner radius. Both are calibration constants, not
 * design tokens — [com.myfinances.designsystem.dimension.BiyuyoRadii] has no
 * dedicated small-tile radius, and the token sheet does not pin an exact tile
 * size. Follow-up: promote to a real token once a second caller needs the
 * same tile treatment (see [com.myfinances.ui.entry.AccountCard]'s own,
 * slightly different, tile size/radius pair for the same open question).
 */
private val iconTileSize = 34.dp
private val iconTileRadius = 11.dp
private val amountFontSize = 13.sp
private val titleFontSize = 13.sp
private val subtitleFontSize = 11.sp

/**
 * A transparent list row for an entry (an income/expense/transfer line item):
 * a leading icon tile, a title + optional subtitle, and a trailing signed
 * amount. Dumb, non-surface — there is no `style: SurfaceStyle` parameter,
 * because a row is always read sitting ON a containing card (e.g. a
 * dashboard "recent activity" card), never as its own surface.
 *
 * [icon] is rendered by the caller rather than resolved here: icons are not
 * a `core/ui` concern (see [com.myfinances.ui.amount.AmountDisplay]'s own
 * "caller formats, component only lays out" split). There is deliberately no
 * separate `iconTint` parameter — the caller already colors [icon] inside
 * that slot, so a second tint input would be redundant state that could
 * drift from what the slot actually renders.
 *
 * [amount] is a fully-formatted string INCLUDING its sign and currency
 * symbol (e.g. "−Bs. 640", "+USD 450") — same "caller formats, component
 * glues together" split as [com.myfinances.ui.amount.AmountDisplay]. Its
 * color is [amountColor], the same semantic color [icon] and
 * [iconContainerColor] are drawn from: this pairing is the design's
 * "never color alone" rule — the icon, its container, and the amount's sign
 * always travel together, so color is never the only signal.
 *
 * [onClick] `null` renders a non-interactive row (e.g. a read-only summary);
 * non-null makes the whole row tappable.
 */
@Composable
fun EntryRow(
    icon: @Composable () -> Unit,
    iconContainerColor: Color?,
    title: String,
    amount: String,
    amountColor: Color,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val amountStyle = typography.display.copy(fontSize = amountFontSize, color = amountColor)
    val titleStyle = typography.body.copy(fontSize = titleFontSize, color = colors.onSurface)
    val subtitleStyle = typography.body.copy(fontSize = subtitleFontSize, color = colors.onSurface3)

    var rowModifier = modifier
    if (onClick != null) {
        rowModifier = rowModifier.clickable(onClick = onClick)
    }
    rowModifier = rowModifier.padding(vertical = spacing.sm)

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(iconTileSize)
                .background(iconContainerColor ?: colors.surfaceVariant, RoundedCornerShape(iconTileRadius)),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }

        Column(modifier = Modifier.weight(1f)) {
            BasicText(text = title, style = titleStyle)
            if (subtitle != null) {
                BasicText(text = subtitle, style = subtitleStyle)
            }
        }

        BasicText(text = amount, style = amountStyle)
    }
}

@Preview
@Composable
private fun EntryRowExpenseLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        EntryRow(
            icon = { BasicText(text = "↑", style = BiyuyoTheme.typography.body) },
            iconContainerColor = BiyuyoTheme.semanticColors.expense.bg,
            title = "Groceries",
            subtitle = "Cash · Today",
            amount = "−Bs. 640",
            amountColor = BiyuyoTheme.semanticColors.expense.fg,
        )
    }
}

@Preview
@Composable
private fun EntryRowExpenseDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        EntryRow(
            icon = { BasicText(text = "↑", style = BiyuyoTheme.typography.body) },
            iconContainerColor = BiyuyoTheme.semanticColors.expense.bg,
            title = "Groceries",
            subtitle = "Cash · Today",
            amount = "−Bs. 640",
            amountColor = BiyuyoTheme.semanticColors.expense.fg,
        )
    }
}

@Preview
@Composable
private fun EntryRowIncomeLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        EntryRow(
            icon = { BasicText(text = "↓", style = BiyuyoTheme.typography.body) },
            iconContainerColor = BiyuyoTheme.semanticColors.income.bg,
            title = "Salary",
            subtitle = "Bank · Yesterday",
            amount = "+USD 450",
            amountColor = BiyuyoTheme.semanticColors.income.fg,
        )
    }
}

@Preview
@Composable
private fun EntryRowIncomeDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        EntryRow(
            icon = { BasicText(text = "↓", style = BiyuyoTheme.typography.body) },
            iconContainerColor = BiyuyoTheme.semanticColors.income.bg,
            title = "Salary",
            subtitle = "Bank · Yesterday",
            amount = "+USD 450",
            amountColor = BiyuyoTheme.semanticColors.income.fg,
        )
    }
}
