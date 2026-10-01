package com.myfinances.ui.toggle

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.alpha
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.BiyuyoColors
import com.myfinances.designsystem.dimension.BiyuyoOpacity

/**
 * The switch's own footprint, transcribed from `AccountEdit.dc.html` and
 * `FuenteIngresoEdit.dc.html`, which draw it identically: a 44 by 26 track
 * with a 20 knob inset 3 on every side. None of the three is on the spacing
 * scale — a switch is a fixed control, not a laid-out box — so they are
 * calibrations rather than tokens.
 */
private val trackWidth: Dp = 44.dp
private val trackHeight: Dp = 26.dp
private val knobSize: Dp = 20.dp
private val knobInset: Dp = 3.dp

/**
 * The track colour as a pure function of state, so the mapping is testable
 * without rendering a frame. Only the ON track takes [checkedTint]; an off
 * switch is the same quiet grey whatever hue the on state would have.
 */
internal fun switchTrackColor(checked: Boolean, colors: BiyuyoColors, checkedTint: Color?): Color =
    if (checked) checkedTint ?: colors.primary else colors.surface3

/**
 * A two-state switch: on/off, with the knob sliding between the ends.
 *
 * Distinct from [com.myfinances.ui.toggle.SegmentedToggle], which picks ONE OF
 * SEVERAL and is a different control entirely — the kit had that one and not
 * this, so the settings-style rows that need a plain on/off had nothing to
 * reuse.
 *
 * The knob ANIMATES rather than snapping, per the motion rules: this is a
 * user-triggered state change, and the travel is what tells the user their tap
 * landed. `motion.quick` matches the reference's own 150ms.
 *
 * [checkedTint] swaps the brand colour of the ON track for another (the entry
 * form paints its debt switch in the colour of the type being saved); `null`
 * keeps primary.
 *
 * Uses `toggleable` rather than `clickable`, which is what puts the on/off
 * state into the accessibility tree — a switch a screen reader announces as a
 * button, with no state, is a switch nobody can use.
 */
@Composable
fun BiyuyoSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checkedTint: Color? = null,
) {
    val colors = BiyuyoTheme.colors
    val motion = BiyuyoTheme.motion

    val knobOffset by animateDpAsState(
        targetValue = if (checked) trackWidth - knobSize - knobInset * 2 else 0.dp,
        // Decelerating: the knob arrives and settles rather than stopping
        // dead, which is what makes the travel read as a physical throw.
        animationSpec = tween(motion.quick, easing = motion.enter),
        label = "BiyuyoSwitchKnob",
    )

    Box(
        modifier = modifier
            // Faded as a WHOLE rather than per-part: a disabled switch that
            // still painted a full-strength track and knob looked exactly like
            // an enabled one, which the three-state golden caught — the user
            // could see the state but not that it was locked.
            .alpha(if (enabled) 1f else BiyuyoOpacity.disabled)
            .size(width = trackWidth, height = trackHeight)
            .background(
                color = switchTrackColor(checked, colors, checkedTint),
                shape = CircleShape,
            )
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(knobInset),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(knobSize)
                .background(color = colors.switchKnob, shape = CircleShape),
        )
    }
}
