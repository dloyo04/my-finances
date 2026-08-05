package com.myfinances.ui.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.myfinances.designsystem.BiyuyoTheme

/**
 * How much wider a control gets while held, matching the backdrop tutorial's
 * interactive example: `(width + 16dp) / width`.
 *
 * A FIXED dp growth, not a fixed ratio, and that is the whole trick. A small
 * control swells proportionally more than a wide one, so the press reads as
 * the same physical push regardless of the control's size — a constant ratio
 * makes big elements lurch and small ones barely move. It also GROWS rather
 * than shrinks: the surface rises toward the finger instead of retreating
 * from it.
 */
private val defaultPressGrowth = 16.dp

/**
 * Shared press-feedback for any tappable surface — button, chip, selectable
 * card. Scales the whole node by [growth] while [interactionSource] reports a
 * press, via [BiyuyoTheme.motion]'s press spring so release overshoots
 * slightly and settles, matching the design system's hard rule against a
 * user-triggered state snapping.
 *
 * Promoted out of `BiyuyoButton` (`core/ui/button`) the moment a second
 * caller — `AccountTypeGrid`'s onboarding chips — needed the identical
 * feedback instead of the platform default ripple/indication highlight, same
 * precedent as every other value promoted to a shared spot on its second call
 * site (AGENTS.md Design Tokens clause 3). The caller supplies its OWN
 * [interactionSource] and is responsible for wiring `indication = null` on
 * its own `clickable`/`selectable`/`toggleable` — this modifier replaces the
 * ripple, it does not remove it.
 */
@Composable
fun Modifier.pressGrowth(interactionSource: InteractionSource, growth: Dp = defaultPressGrowth): Modifier {
    val pressSpec = BiyuyoTheme.motion.press
    val pressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = pressSpec,
        label = "pressGrowthProgress",
    )
    return this.graphicsLayer {
        // Resolved here rather than up in composition because the growth is
        // relative to the control's MEASURED width, which only exists at draw
        // time.
        if (size.width > 0f) {
            val maxScale = (size.width + growth.toPx()) / size.width
            val scale = lerp(1f, maxScale, pressProgress)
            scaleX = scale
            scaleY = scale
        }
    }
}
