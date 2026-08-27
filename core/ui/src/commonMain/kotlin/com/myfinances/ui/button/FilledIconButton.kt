package com.myfinances.ui.button

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.dimension.minimumTouchTargetSize
import com.myfinances.designsystem.dimension.smallGlyphIconSize
import com.myfinances.ui.color.onColorFor
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.motion.pressGrowth

/**
 * The button's diameter, measured off the screen headers that use it. Below the
 * 48 minimum touch target on purpose — see the note on the touch target in
 * [FilledIconButton] — and therefore not a token: it is the size of a drawn
 * circle, not of the thing a finger has to hit.
 */
private val iconButtonSize: Dp = 40.dp

/**
 * A circular, solid-filled action carrying a glyph and nothing else. The header
 * affordance every list screen in the design puts opposite its title.
 *
 * Deliberately not a variant of [FilledButton]. That one is a label in a pill
 * whose width follows its text and whose whole point is a word; this is a fixed
 * circle whose meaning is carried entirely by an icon, and the two share a fill
 * colour and nothing else. Folding them together would mean a label parameter
 * that must be empty and a width that must be ignored.
 *
 * [contentDescription] is required rather than nullable. There is no text here
 * for a screen reader to fall back on, so an omitted description does not
 * degrade the button — it deletes it.
 *
 * The drawn circle is smaller than the minimum touch target, which is what the
 * reference specifies. The gap is closed by the surrounding hit area rather
 * than by inflating the circle: `minimumTouchTargetSize` is applied to the
 * clickable, so the target meets the guideline while the button still looks the
 * size it was drawn.
 *
 * [size] and [glyphSize] default to the header affordance's own figures and are
 * parameters only because the shell's centre slot is drawn larger — the same
 * button in a place the reference gives its own measurements. They move
 * TOGETHER on purpose: a circle resized without its glyph is a button that
 * grew a margin.
 */
@Composable
fun FilledIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = BiyuyoTheme.colors.primary,
    size: Dp = iconButtonSize,
    glyphSize: Dp = smallGlyphIconSize,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .defaultMinSize(minimumTouchTargetSize, minimumTouchTargetSize)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .pressGrowth(interactionSource)
                .background(containerColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            BiyuyoIcon(
                icon = icon,
                contentDescription = contentDescription,
                tint = onColorFor(containerColor),
                size = glyphSize,
            )
        }
    }
}
