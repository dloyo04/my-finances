package com.myfinances.ui.card

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.dimension.collapseCaretIconSize
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.ui.icon.BiyuyoIcon

/**
 * How far the caret turns between closed and open. The reference swaps one
 * glyph for another — `caret-right` for `caret-down` — which is the same
 * quarter turn drawn twice, and swapping cannot be animated.
 */
private const val caretOpenRotation = 90f

/**
 * The caret that reports whether a [CollapsibleGroupCard] is open.
 *
 * Rotates rather than swapping glyphs. The design rules require a
 * user-triggered state change to animate rather than snap, and two separate
 * icons can only ever cut between frames — so this draws the closed glyph once
 * and turns it, which is the same two positions the reference specifies with
 * the movement between them left intact.
 */
@Composable
fun CollapseCaret(
    icon: ImageVector,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = BiyuyoTheme.colors.onSurface3,
    size: Dp = collapseCaretIconSize,
) {
    val motion = BiyuyoTheme.motion
    val rotation by animateFloatAsState(
        targetValue = if (expanded) caretOpenRotation else 0f,
        animationSpec = tween(
            durationMillis = motion.quick,
            easing = if (expanded) motion.enter else motion.exit,
        ),
        label = "collapseCaret",
    )
    BiyuyoIcon(
        icon = icon,
        contentDescription = null,
        tint = tint,
        size = size,
        modifier = modifier.rotate(rotation),
    )
}

/**
 * A card whose header stays put while its body opens and closes.
 *
 * Distinct from [GroupedCard], which holds a fixed run of rows: this one is the
 * container the category tree is built from, where a root row is always visible
 * and its children come and go.
 *
 * **It pads nothing.** The reference pads each ROW instead of the card, which is
 * what lets a divider run edge to edge rather than inset with the content —
 * exactly the deviation recorded in [GroupedCard]'s own documentation. A
 * container that opens and closes makes that difference visible, since a padded
 * card would show its own inset appearing and disappearing with the body.
 *
 * [expanded] is hoisted rather than remembered here, the same rule the sheet
 * follows: which groups are open belongs to the screen's state holder, so a
 * configuration change cannot collapse a tree the user just opened, and a test
 * can drive it directly.
 *
 * [onHeaderClick] applies to the header area only. A trailing action drawn
 * inside [header] with its own click handler consumes its taps before they
 * reach here, so an archive button never doubles as a toggle.
 */
@Composable
fun CollapsibleGroupCard(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onHeaderClick: (() -> Unit)? = null,
    shape: Shape = BiyuyoTheme.shapes.accountCard,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    header: @Composable () -> Unit,
    // Defaulted because a root with no children is an ordinary case, not a
    // degenerate one — the reference draws those with a drag handle where the
    // caret would go, and requiring an empty lambda would make every such call
    // site carry a placeholder.
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val motion = BiyuyoTheme.motion
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(shape, SurfaceRole.Card))
            // Clipped so a child row's fill and its divider stop at the rounded
            // corners. Invisible on a solid tier, obvious on glass — and the
            // body sliding out from under the header makes it obvious on both.
            .clip(shape),
    ) {
        Column(
            modifier = if (onHeaderClick == null) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.fillMaxWidth().clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onHeaderClick,
                )
            },
        ) {
            header()
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = tween(motion.standard, easing = motion.enter),
            ) + fadeIn(tween(motion.quick, easing = motion.enter)),
            exit = shrinkVertically(
                animationSpec = tween(motion.standard, easing = motion.exit),
            ) + fadeOut(tween(motion.quick, easing = motion.exit)),
        ) {
            Column(content = content)
        }
    }
}
