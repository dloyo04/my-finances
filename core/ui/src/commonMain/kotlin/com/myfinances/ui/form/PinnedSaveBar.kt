package com.myfinances.ui.form

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ui.button.PrimaryCtaButton

/**
 * The bar's own padding, transcribed from the reference forms: `12px 16px
 * 22px`. The bottom is deliberately larger than the top — it is clearing the
 * gesture area, not balancing the button.
 */
private val saveBarTopPadding: Dp = 12.dp
private val saveBarHorizontalPadding: Dp = 16.dp
private val saveBarBottomPadding: Dp = 22.dp

/** The hairline that separates the bar from the scrolling form above it. */
private val saveBarDividerThickness: Dp = 1.dp

/**
 * The bar that holds a form's commit action against the bottom of the screen.
 *
 * OPAQUE on purpose, and this is the whole reason it is a component rather
 * than a button with a modifier. The form scrolls underneath it, so a
 * translucent bar would show field text sliding behind the button; the fill
 * plus the hairline above it are what make the action read as fixed furniture
 * instead of as content that happens to be at the bottom.
 *
 * It takes the ACTION, not a slot, because every reference form puts exactly
 * one primary commit here. A slot would invite a second button into a place
 * that has room for one.
 *
 * [enabled] is passed straight through rather than being derived: validity
 * belongs to the screen's state, and a bar that tried to work it out would be
 * business logic in the UI layer.
 */
@Composable
fun PinnedSaveBar(
    label: String,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = BiyuyoTheme.colors

    Column(modifier = modifier.fillMaxWidth().background(colors.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(saveBarDividerThickness)
                .background(colors.outline),
        )
        Column(
            modifier = Modifier.padding(
                start = saveBarHorizontalPadding,
                end = saveBarHorizontalPadding,
                top = saveBarTopPadding,
                bottom = saveBarBottomPadding,
            ),
        ) {
            PrimaryCtaButton(
                label = label,
                onClick = onSave,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
