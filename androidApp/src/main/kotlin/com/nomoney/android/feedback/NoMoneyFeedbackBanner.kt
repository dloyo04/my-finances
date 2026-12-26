package com.nomoney.android.feedback

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.minimumTouchTargetSize

/** Discrete visual feedback; publisher owns timing, sounds and haptic channels. */
@Composable
fun NoMoneyFeedbackBanner(
    message: FeedbackBannerMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val motion = NoMoneyTheme.motion
    var lastMessage by remember { mutableStateOf(message) }
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = message != null
    val exitFinished = visibility.isIdle && !visibility.currentState
    SideEffect {
        if (message != null) lastMessage = message
        else if (exitFinished) lastMessage = null
    }
    val shown = message ?: lastMessage

    AnimatedVisibility(
        visibleState = visibility,
        modifier = modifier.statusBarsPadding().padding(top = spacing.sm),
        enter = slideInVertically(tween(motion.quick, easing = motion.enter), initialOffsetY = { -it }) +
            fadeIn(tween(motion.quick, easing = motion.enter)),
        exit = slideOutVertically(tween(motion.quick, easing = motion.exit), targetOffsetY = { -it }) +
            fadeOut(tween(motion.quick, easing = motion.exit)),
    ) {
        if (shown != null) key(shown.id) {
            val failed = shown.kind == FeedbackKind.ERROR
            val color = if (failed) colors.primary else colors.onSurface
            Box(
                modifier = Modifier
                    .size(minimumTouchTargetSize + spacing.sm)
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(colors.surface)
                    .clickable(enabled = message != null, onClickLabel = "Cerrar aviso", onClick = onDismiss)
                    .semantics {
                        liveRegion = if (failed) LiveRegionMode.Assertive else LiveRegionMode.Polite
                        stateDescription = if (failed) "Error" else "Confirmado"
                        // Preserve the actual result for assistive technology, without visible text.
                        contentDescription = shown.text
                    },
                contentAlignment = Alignment.Center,
            ) {
                FeedbackPixelMark(failed, color)
            }
        }
    }
}

@Composable
private fun FeedbackPixelMark(failed: Boolean, color: Color) {
    val spacing = NoMoneyTheme.spacing
    val motion = NoMoneyTheme.motion
    val gridColor = NoMoneyTheme.colors.onSurface.copy(alpha = 0.10f)
    val points = remember(failed) { feedbackPixelPath(failed) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(failed) {
        progress.animateTo(1f, tween(motion.standard, easing = motion.enter))
    }
    Canvas(Modifier.size(spacing.xxl)) {
        val step = size.width / 7f
        val pixel = step * 0.72f
        val inset = (step - pixel) / 2f
        for (y in 0..6) for (x in 0..6) {
            drawRect(gridColor, Offset(x * step + inset, y * step + inset), Size(pixel, pixel))
        }
        points.forEachIndexed { index, (x, y) ->
            val alpha = (progress.value * points.size - index).coerceIn(0f, 1f)
            drawRect(color.copy(alpha = color.alpha * alpha), Offset(x * step + inset, y * step + inset), Size(pixel, pixel))
        }
    }
}
