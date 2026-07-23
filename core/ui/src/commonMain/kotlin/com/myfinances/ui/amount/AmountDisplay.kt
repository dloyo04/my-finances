package com.myfinances.ui.amount

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.myfinances.designsystem.BiyuyoTheme
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.badge.StatusBadge`: this file
// stays on the JetBrains `Preview` alias rather than the deprecated warning's
// androidx-namespaced suggestion, which does not yet resolve on this
// project's iOS klib targets.

/**
 * Fraction applied to [BiyuyoTheme.typography]'s display size to derive the
 * default currency-symbol style. A calibration constant, not a design
 * token — the token sheet defines no dedicated small-mono style; the design
 * only shows the symbol reading noticeably smaller than the amount it sits
 * next to.
 */
private const val CURRENCY_SYMBOL_SCALE = 0.5f

/**
 * The design's baseline-aligned amount readout: a smaller, muted currency
 * [symbol] next to a large, colored [amount], with an optional leading
 * [sign] glyph glued directly onto [amount].
 *
 * A dumb, non-surface component — there is no `style: SurfaceStyle`
 * parameter, because this renders as plain text on whatever card already
 * contains it rather than drawing a fill of its own. It also never imports
 * `:shared:*`: the caller is responsible for formatting a `Money` value into
 * these plain strings (see `com.myfinances.money.MoneyDisplayFormatter`) —
 * this component only glues back together the parts that formatter
 * deliberately keeps separate (`sign.glyph`, `symbol`, `amount`).
 *
 * The design's two readout sizes — the ~42sp dashboard balance and the
 * ~46sp add-entry input — are one component with two [amountStyle] values,
 * not two components: the caller passes [BiyuyoTheme]'s `typography.display`
 * for the former and `display.copy(fontSize = 46.sp)` for the latter. Color
 * is likewise never hardcoded here — both [amountStyle] and [currencyStyle]
 * carry whatever color the caller resolves for the value's semantic role
 * (income green, expense red, or a plain neutral for signless transfers).
 */
@Composable
fun AmountDisplay(
    symbol: String,
    amount: String,
    sign: String? = null,
    amountStyle: TextStyle = BiyuyoTheme.typography.display,
    currencyStyle: TextStyle = amountStyle.copy(
        fontSize = amountStyle.fontSize * CURRENCY_SYMBOL_SCALE,
        color = BiyuyoTheme.colors.onSurfaceVariant,
    ),
    modifier: Modifier = Modifier,
) {
    val signedAmount = if (sign != null) sign + amount else amount

    Row(modifier = modifier) {
        BasicText(
            text = symbol,
            modifier = Modifier.alignByBaseline(),
            style = currencyStyle,
        )
        Spacer(modifier = Modifier.width(BiyuyoTheme.spacing.xs))
        BasicText(
            text = signedAmount,
            modifier = Modifier.alignByBaseline(),
            style = amountStyle,
        )
    }
}

@Preview
@Composable
private fun AmountDisplayBalanceLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        AmountDisplay(
            symbol = "$",
            amount = "1,250.00",
            sign = "+",
            amountStyle = BiyuyoTheme.typography.display.copy(color = BiyuyoTheme.semanticColors.income.fg),
        )
    }
}

@Preview
@Composable
private fun AmountDisplayBalanceDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        AmountDisplay(
            symbol = "$",
            amount = "1,250.00",
            sign = "+",
            amountStyle = BiyuyoTheme.typography.display.copy(color = BiyuyoTheme.semanticColors.income.fg),
        )
    }
}

@Preview
@Composable
private fun AmountDisplayInputLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        AmountDisplay(
            symbol = "$",
            amount = "42.00",
            sign = "−",
            amountStyle = BiyuyoTheme.typography.display.copy(
                fontSize = 46.sp,
                color = BiyuyoTheme.semanticColors.expense.fg,
            ),
        )
    }
}

@Preview
@Composable
private fun AmountDisplayInputDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        AmountDisplay(
            symbol = "$",
            amount = "42.00",
            sign = "−",
            amountStyle = BiyuyoTheme.typography.display.copy(
                fontSize = 46.sp,
                color = BiyuyoTheme.semanticColors.expense.fg,
            ),
        )
    }
}
