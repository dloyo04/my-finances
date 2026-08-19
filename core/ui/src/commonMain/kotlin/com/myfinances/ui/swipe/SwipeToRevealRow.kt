package com.myfinances.ui.swipe

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ui.icon.BiyuyoIcon
import kotlin.math.roundToInt

/**
 * The revealed panel's width, transcribed from `AccountsList.dc.html`: 74.
 */
private val revealedActionWidth: Dp = 74.dp

/**
 * How far the row has to travel before letting go COMMITS the reveal rather
 * than springing back. Half the panel: past the midpoint the user has clearly
 * asked for it, before it they were probably scrolling.
 */
private const val commitFraction = 0.5f

/**
 * A list row that reveals a single action when dragged to the left.
 *
 * The gesture is a SHORTCUT, never the only way through. Dragging is invisible
 * — nothing on screen says it is available — and it is unusable to anyone
 * driving the app by switch or screen reader, so the same action is published
 * as a custom accessibility action on the row. A destructive operation
 * reachable only by an undiscoverable gesture is not a feature.
 *
 * Reveals ONE action, not a set. Every reference list that swipes offers
 * exactly one, and a row that hid two behind a drag would make the user guess
 * how far to pull.
 */
@Composable
fun SwipeToRevealRow(
    actionLabel: String,
    actionIcon: ImageVector,
    actionTint: Color,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val motion = BiyuyoTheme.motion
    val actionWidthPx = with(density) { revealedActionWidth.toPx() }

    var dragOffset by remember { mutableFloatStateOf(0f) }
    var revealed by remember { mutableStateOf(false) }

    val settledOffset by animateFloatAsState(
        targetValue = if (revealed) -actionWidthPx else 0f,
        animationSpec = tween(motion.quick, easing = motion.enter),
        label = "SwipeToRevealOffset",
    )
    // While a finger is down the row follows it exactly; once it lifts, the
    // animated value takes over. Blending the two would make the row lag
    // behind the drag, which reads as a dropped gesture.
    val offset = if (dragOffset != 0f) dragOffset else settledOffset

    Box(modifier = modifier.fillMaxWidth()) {
        RevealedAction(
            label = actionLabel,
            icon = actionIcon,
            tint = actionTint,
            onClick = {
                revealed = false
                onAction()
            },
            modifier = Modifier.align(Alignment.CenterEnd),
        )

        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        placeable.placeRelative(IntOffset(offset.roundToInt(), 0))
                    }
                }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        // Clamped to the panel: the row cannot be pulled past
                        // what it reveals, and cannot be pushed right of rest.
                        dragOffset = (dragOffset + delta).coerceIn(-actionWidthPx, 0f)
                    },
                    onDragStarted = { dragOffset = if (revealed) -actionWidthPx else 0f },
                    onDragStopped = {
                        revealed = dragOffset <= -actionWidthPx * commitFraction
                        dragOffset = 0f
                    },
                )
                // Merged, and carrying the action, on the CONTENT rather than
                // on the outer box. Merging makes a screen reader announce the
                // row as one thing instead of reading its columns as loose
                // fragments; keeping it off the outer box leaves the revealed
                // panel a separate target rather than folding its label into
                // the row's own announcement.
                .semantics(mergeDescendants = true) {
                    customActions = listOf(
                        CustomAccessibilityAction(actionLabel) {
                            onAction()
                            true
                        },
                    )
                },
        ) {
            content()
        }
    }
}

@Composable
private fun RevealedAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier
            .width(revealedActionWidth)
            .fillMaxHeight()
            .background(tint, BiyuyoTheme.shapes.card)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BiyuyoIcon(
            icon = icon,
            contentDescription = null,
            tint = colors.switchKnob,
        )
        BasicText(
            text = label,
            style = typography.caption.copy(
                color = colors.switchKnob,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
    }
}
