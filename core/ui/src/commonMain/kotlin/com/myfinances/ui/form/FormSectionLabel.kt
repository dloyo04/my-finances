package com.myfinances.ui.form

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import com.myfinances.designsystem.BiyuyoTheme

/**
 * The tracking every uppercase label in the reference forms carries.
 *
 * Uppercase text at a small size sets too tight without it — the letterforms
 * collide and the label reads as a smudge rather than as a heading. A
 * calibration rather than a token because it applies to exactly one text role;
 * the moment a second one wants it, it belongs in the typography scale.
 */
private val sectionLabelTracking: TextUnit = 0.05.em

/**
 * The uppercase heading above a group of form fields — "NOMBRE", "TIPO DE
 * CUENTA", "MONEDA".
 *
 * Every edit screen in the design stacks its fields under one of these, and
 * they are what turns a long form into readable sections. The style is
 * deliberately NOT `typography.caption` as-is: the weight, the case and the
 * tracking together are what make it read as a section heading rather than as
 * small print, and reproducing all three at each call site is how they drift.
 */
@Composable
fun FormSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    BasicText(
        // Uppercased HERE rather than asking callers to shout in their string
        // constants: the copy belongs to the product in its natural case, and
        // a label that is only uppercase by convention is one a translator or
        // a screen reader has no way to recover.
        text = text.uppercase(),
        modifier = modifier,
        style = BiyuyoTheme.typography.caption.copy(
            color = colors.onSurface3,
            fontWeight = FontWeight.Bold,
            letterSpacing = sectionLabelTracking,
        ),
    )
}
