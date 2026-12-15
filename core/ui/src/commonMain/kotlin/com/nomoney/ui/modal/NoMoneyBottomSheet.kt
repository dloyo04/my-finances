package com.nomoney.ui.modal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.background.nothingDotMatrixBackground
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.designsystem.surface.SurfaceStyle

/** The test tag a behavior test drives a drag gesture against. */
const val NoMoneyBottomSheetTestTag = "nomoney_bottom_sheet"

/**
 * How far down a drag must travel before it counts as "dismiss" rather than
 * an idle touch. A calibration, not a transcription: `MenuMas.dc.html` draws
 * the sheet at rest and specifies no gesture, so the reference cannot settle
 * this one. Roughly a third of a small phone's thumb-reach.
 */
private val dragDismissThreshold: Dp = 56.dp

/**
 * The drag handle bar's own footprint, transcribed from `MenuMas.dc.html`,
 * which draws it 38 by 5 with a pill radius.
 */
private val dragHandleSize = DpSize(width = 38.dp, height = 5.dp)

/**
 * The `core/ui` bottom sheet primitive (design decision D1 — see the design
 * doc for the full mechanism note).
 *
 * In-composition overlay, NOT `androidx.compose.ui.window.Dialog`: a
 * separate platform window cannot sample the app's single backdrop layer, so
 * the glass tier would degrade to a flat fill inside it. The caller places
 * this last in its own root `Box`, the same layering the shell already uses
 * for the dock.
 *
 * [visible] is hoisted, never `remember`ed here: the owning ViewModel holds
 * which overlay is open so a config change cannot desync it, and a behavior
 * test can drive it directly. There is deliberately no `BackHandler` — that
 * is Android-only and this module is commonMain; the composition root wires
 * it, exactly as it already does for onboarding.
 */
@Composable
fun NoMoneyBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = NoMoneyTheme.motion
    val density = LocalDensity.current
    val thresholdPx = with(density) { dragDismissThreshold.toPx() }

    PlatformBackHandler(enabled = visible, onBack = onDismiss)

    Box(modifier = modifier.fillMaxSize()) {
        ModalScrim(visible = visible, onDismiss = onDismiss)

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(
                animationSpec = tween(motion.standard, easing = motion.enter),
                initialOffsetY = { fullHeight -> fullHeight },
            ) + fadeIn(tween(motion.standard, easing = motion.enter)),
            exit = slideOutVertically(
                animationSpec = tween(motion.quick, easing = motion.exit),
                targetOffsetY = { fullHeight -> fullHeight },
            ) + fadeOut(tween(motion.quick, easing = motion.exit)),
        ) {
            var draggedPx by remember { mutableFloatStateOf(0f) }

            Column(
                modifier = Modifier
                    .testTag(NoMoneyBottomSheetTestTag)
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.sheet)
                    .nothingDotMatrixBackground(NoMoneyTheme.isDark)
                    .background(NoMoneyTheme.colors.surface.copy(alpha = 0.82f))
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            draggedPx = (draggedPx + delta).coerceAtLeast(0f)
                        },
                        onDragStopped = {
                            if (draggedPx > thresholdPx) onDismiss()
                            draggedPx = 0f
                        },
                    )
                    .padding(bottom = NoMoneyTheme.spacing.lg)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                DragHandle()
                content()
            }
        }
    }
}

@Composable
private fun ColumnScope.DragHandle() {
    Box(
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(vertical = NoMoneyTheme.spacing.sm)
            .size(dragHandleSize.width, dragHandleSize.height)
            .background(NoMoneyTheme.colors.outline, NoMoneyTheme.shapes.pill),
    )
}
