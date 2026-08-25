package com.myfinances.ui.button

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.dimension.minimumTouchTargetSize
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.motion.pressGrowth

/**
 * A bare tappable glyph — no fill, no container, just an icon that answers.
 *
 * The trailing affordance on a list row is this: a small mark whose whole
 * meaning is its shape.
 *
 * Deliberately not a variant of [FilledIconButton]. That one draws a circle and
 * takes its glyph colour FROM that circle's fill, so the fill is the thing it
 * cannot do without; this one has no fill at all and takes its tint from the
 * surface it sits on. Folding them together would mean a container colour that
 * must be transparent and a diameter that must be ignored.
 *
 * [contentDescription] is required rather than nullable, for the same reason it
 * is in [FilledIconButton]: there is no text here for a screen reader to fall
 * back on, so an omitted description does not degrade the control — it deletes
 * it.
 *
 * [size] is the drawn glyph. The hit area is the CALLER's to widen, and this
 * component deliberately does not widen it for them: inside a list row a box
 * padded out to `minimumTouchTargetSize` takes that width from the name beside
 * it, which pushes the caption onto a second line and makes every row taller
 * than the reference draws it. [FilledIconButton] can afford that split because
 * it lives in a header with slack around it; a row affordance does not.
 *
 * That leaves a real tension — the reference's own target is smaller than the
 * accessibility minimum — and it is recorded here rather than silently resolved
 * one way or the other, because resolving it changes how every list in the app
 * looks.
 */
@Composable
fun IconActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier,
    tint: Color = BiyuyoTheme.colors.onSurface3,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minimumTouchTargetSize)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BiyuyoIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = tint,
            size = size,
            modifier = Modifier.pressGrowth(interactionSource),
        )
    }
}
