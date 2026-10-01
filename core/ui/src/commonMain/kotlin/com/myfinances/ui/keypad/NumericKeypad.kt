package com.myfinances.ui.keypad

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Backspace
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.dimension.smallGlyphIconSize
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.motion.pressGrowth
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * A key's height, measured from `AddEntry.dc.html`'s keypad (46px). Off the
 * spacing scale, so it stays a calibrated constant with this note rather than a
 * token, same precedent as `BiyuyoRadii.card`. `EntitySwatchTile`'s 46dp is the
 * same number in a different role — a square tile's side, not a key's height.
 */
private val keypadKeyHeight = 46.dp

/**
 * The gap between keys, in both directions, measured from the same reference
 * (7px). It sits between `xs` (4) and `sm` (8); rounding it to `sm` would make
 * a four-row grid a few pixels taller than the design it is transcribed from.
 */
private val keypadGap = 7.dp

/**
 * One key press. Digits carry their value so the caller appends text without
 * parsing a label; the decimal point and backspace carry none because their
 * meaning is the key itself.
 */
sealed interface KeypadKey {

    /** A digit from 0 to 9. */
    data class Digit(val value: Int) : KeypadKey {
        init {
            require(value in 0..9) { "A keypad digit is 0 to 9 but was $value" }
        }
    }

    /** The decimal point. Whether it is accepted is the caller's rule, not the keypad's. */
    data object Decimal : KeypadKey

    /** Remove the last typed character. */
    data object Backspace : KeypadKey
}

private val keypadRows: List<List<KeypadKey>> = listOf(
    listOf(KeypadKey.Digit(1), KeypadKey.Digit(2), KeypadKey.Digit(3)),
    listOf(KeypadKey.Digit(4), KeypadKey.Digit(5), KeypadKey.Digit(6)),
    listOf(KeypadKey.Digit(7), KeypadKey.Digit(8), KeypadKey.Digit(9)),
    listOf(KeypadKey.Decimal, KeypadKey.Digit(0), KeypadKey.Backspace),
)

/**
 * The 3x4 amount keypad (`1 2 3 / 4 5 6 / 7 8 9 / . 0 backspace`) that replaces
 * the system keyboard on an entry form.
 *
 * A dumb component: it reports one [KeypadKey] per tap and knows nothing about
 * currencies, precision or what a "valid" amount is. Deciding that a second
 * decimal point is refused, or that a JPY amount takes no fraction, is the
 * caller's rule, because it depends on the account the amount belongs to.
 * There is no text field anywhere in it, so nothing can summon the system
 * keyboard.
 *
 * Every key resolves its fill from the ambient
 * [com.myfinances.designsystem.LocalSurfaceStyle] through [SurfaceRole.Card], so
 * a screen declares its tier once; nothing here passes a style. Keys grow while
 * held through [pressGrowth], the kit's shared press feedback.
 *
 * The keys are drawn here rather than with the kit's buttons because none of
 * them fits: every button is a padded text pill in body type, and a key is a
 * fixed-height tile holding a mono figure or a glyph. The surface, the press
 * feedback, the icon and the tokens are all the kit's own.
 *
 * [backspaceContentDescription] has no default, the same convention
 * `FormTopBar`'s close and save descriptions use: the backspace key is a glyph
 * with no visible label, and only the caller knows the language to describe it in.
 */
@Composable
fun NumericKeypad(
    onKey: (KeypadKey) -> Unit,
    backspaceContentDescription: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(keypadGap),
    ) {
        keypadRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keypadGap),
            ) {
                row.forEach { key ->
                    KeypadKeyButton(
                        key = key,
                        backspaceContentDescription = backspaceContentDescription,
                        onKey = onKey,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadKeyButton(
    key: KeypadKey,
    backspaceContentDescription: String,
    onKey: (KeypadKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    // The press scale follows the same interaction source `clickable` reports
    // into, so a finger dragged off the key cancels the growth instead of
    // leaving it stuck, and it sits outside the surface so fill and glyph scale
    // as one piece.
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .height(keypadKeyHeight)
            .pressGrowth(interactionSource)
            .then(LocalSurfaceStyle.current.surfaceModifier(BiyuyoTheme.shapes.input, SurfaceRole.Card))
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = { onKey(key) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (key) {
            is KeypadKey.Digit -> KeyFigure(key.value.toString())
            KeypadKey.Decimal -> KeyFigure(".")
            KeypadKey.Backspace -> BiyuyoIcon(
                icon = PhosphorIcons.Regular.Backspace,
                contentDescription = backspaceContentDescription,
                tint = colors.onSurface,
                size = smallGlyphIconSize,
            )
        }
    }
}

@Composable
private fun KeyFigure(text: String) {
    BasicText(
        text = text,
        // The reference's key figure is 20px mono 600: the family and tabular
        // figures come from `display`, the size from `title`, which is 20sp.
        style = BiyuyoTheme.typography.display.copy(
            fontSize = BiyuyoTheme.typography.title.fontSize,
            fontWeight = FontWeight.SemiBold,
        ),
    )
}

@Preview
@Composable
private fun NumericKeypadLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        NumericKeypad(onKey = {}, backspaceContentDescription = "Borrar")
    }
}

@Preview
@Composable
private fun NumericKeypadDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        NumericKeypad(onKey = {}, backspaceContentDescription = "Borrar")
    }
}
