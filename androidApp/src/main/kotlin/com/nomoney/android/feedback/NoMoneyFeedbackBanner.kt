package com.nomoney.android.feedback

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.background.nothingDotMatrixBackground

/**
 * Sleek Nothing OS top-aligned confirmation pill that slides down beneath the status bar,
 * keeping the bottom dock completely clear and unobstructed.
 */
@Composable
fun NoMoneyFeedbackBanner(
    message: FeedbackBannerMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion

    AnimatedVisibility(
        visible = message != null,
        modifier = modifier
            .statusBarsPadding()
            .padding(top = spacing.sm, start = spacing.xl, end = spacing.xl),
        enter = slideInVertically(
            animationSpec = tween(motion.quick, easing = motion.enter),
            initialOffsetY = { -it },
        ) + fadeIn(tween(motion.quick, easing = motion.enter)),
        exit = slideOutVertically(
            animationSpec = tween(motion.quick, easing = motion.exit),
            targetOffsetY = { -it },
        ) + fadeOut(tween(motion.quick, easing = motion.exit)),
    ) {
        if (message != null) {
            val dotColor = when (message.kind) {
                FeedbackKind.SUCCESS -> semantic.income.fg
                FeedbackKind.DELETE -> colors.primary
                FeedbackKind.ERROR -> colors.primary
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .nothingDotMatrixBackground(NoMoneyTheme.isDark)
                    .background(colors.surface.copy(alpha = 0.92f), CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = spacing.lg, vertical = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor, CircleShape),
                )
                BasicText(
                    text = message.text.uppercase(),
                    style = typography.monoLabel.copy(fontSize = 11.sp, color = colors.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
