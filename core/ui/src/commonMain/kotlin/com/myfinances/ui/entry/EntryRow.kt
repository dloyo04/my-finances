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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.ui.icon.BiyuyoIcon
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * The icon tile's size. A calibration constant, not a design token — the token
 * sheet does not pin an exact tile size, and
 * [com.myfinances.ui.entry.AccountCard] deliberately uses a slightly smaller
 * one. The tile's RADIUS is no longer local: this file and `AccountCard` each
 * carried their own near-identical constant, which was exactly the second
 * caller their old follow-up note was waiting for, so both now read
 * [com.myfinances.designsystem.shape.BiyuyoShapes.iconTile].
 */
private val iconTileSize = 34.dp
/**
 * The row's primary line: the title and the amount are set at the same size on
 * purpose, because they are the two halves of one statement — "Groceries" and
 * "−Bs. 640" are read together, and sizing either one above the other would
 * claim a hierarchy the row does not have.
 *
 * A calibration, not a token: it happens to equal
 * [com.myfinances.designsystem.typography.BiyuyoTypography.label]'s 13sp, but
 * that is a coincidence of numbers and not of meaning — `label` is a SemiBold
 * annotation style, while these two override `display` and `body` to bring a
 * hero style down to list-row scale. Promote this only if a SECOND component
 * ever wants "the primary line of a row".
 */
private val rowPrimarySize = 13.sp

/**
 * A transparent list row for an entry (an income/expense/transfer line item):
 * a leading icon tile, a title + optional subtitle, and a trailing signed
 * amount. Dumb, non-surface — there is no `style: SurfaceStyle` parameter,
 * because a row is always read sitting ON a containing card (e.g. a
 * dashboard "recent activity" card), never as its own surface.
 *
 * [icon] is a slot the caller fills rather than a role this row resolves: WHICH
 * glyph means "income" is a design token
 * ([com.myfinances.designsystem.icon.BiyuyoSemanticIcons]), not a row decision
 * — same "caller decides, component only lays out" split as
 * [com.myfinances.ui.amount.AmountDisplay]. Paint it with
 * [com.myfinances.ui.icon.BiyuyoIcon]. There is deliberately no separate
 * `iconTint` parameter — the caller already colors [icon] inside that slot, so
 * a second tint input would be redundant state that could drift from what the
 * slot actually renders.
 *
 * Callers pass `contentDescription = null` for the icon here: [title] and the
 * signed [amount] already announce the row to a screen reader, so describing
 * the glyph too would read the same fact twice.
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
 *
 * [badges] is an optional trailing slot rendered after [subtitle], on its own
 * line inside the same title [Column] — so it inherits that column's leading
 * alignment for free, the same reasoning [icon] and [amount] already document
 * for their own slots. `null` (the default) adds nothing: no extra node, no
 * extra spacing, so every pre-existing caller that never passes it renders
 * byte-identically to before this parameter existed.
 */
@Composable
fun EntryRow(
    icon: @Composable () -> Unit,
    iconContainerColor: Color?,
    title: String,
    amount: String,
    amountColor: Color,
    subtitle: String? = null,
    badges: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val amountStyle = typography.display.copy(fontSize = rowPrimarySize, color = amountColor)
    val titleStyle = typography.body.copy(fontSize = rowPrimarySize, color = colors.onSurface)
    val subtitleStyle = typography.caption.copy(color = colors.onSurface3)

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
                .background(iconContainerColor ?: colors.surfaceVariant, BiyuyoTheme.shapes.iconTile),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }

        Column(modifier = Modifier.weight(1f)) {
            BasicText(text = title, style = titleStyle)
            if (subtitle != null) {
                BasicText(text = subtitle, style = subtitleStyle)
            }
            if (badges != null) {
                badges()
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
            icon = {
                BiyuyoIcon(
                    icon = BiyuyoSemanticIcons.expense,
                    contentDescription = null,
                    tint = BiyuyoTheme.semanticColors.expense.fg,
                )
            },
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
            icon = {
                BiyuyoIcon(
                    icon = BiyuyoSemanticIcons.expense,
                    contentDescription = null,
                    tint = BiyuyoTheme.semanticColors.expense.fg,
                )
            },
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
            icon = {
                BiyuyoIcon(
                    icon = BiyuyoSemanticIcons.income,
                    contentDescription = null,
                    tint = BiyuyoTheme.semanticColors.income.fg,
                )
            },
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
            icon = {
                BiyuyoIcon(
                    icon = BiyuyoSemanticIcons.income,
                    contentDescription = null,
                    tint = BiyuyoTheme.semanticColors.income.fg,
                )
            },
            iconContainerColor = BiyuyoTheme.semanticColors.income.bg,
            title = "Salary",
            subtitle = "Bank · Yesterday",
            amount = "+USD 450",
            amountColor = BiyuyoTheme.semanticColors.income.fg,
        )
    }
}
