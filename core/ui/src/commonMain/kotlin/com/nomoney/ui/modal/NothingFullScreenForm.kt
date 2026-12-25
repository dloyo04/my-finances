package com.nomoney.ui.modal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.background.nothingDotMatrixBackground
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.icon.NoMoneyIcon

/**
 * Full-screen Nothing OS form overlay for multi-field creation/editing flows
 * (Budgets, Goals, Recurring, etc.) that would feel cramped inside a bottom sheet.
 *
 * Paints the full-bleed dot-matrix canvas with a crisp `← ● TÍTULO` header,
 * generous vertical breathing room, and an optional pinned bottom action bar.
 */
@Composable
fun NothingFullScreenForm(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion

    PlatformBackHandler(enabled = visible, onBack = onDismiss)

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = slideInVertically(
            animationSpec = tween(motion.standard, easing = motion.enter),
            initialOffsetY = { it / 6 },
        ) + fadeIn(tween(motion.standard, easing = motion.enter)),
        exit = slideOutVertically(
            animationSpec = tween(motion.quick, easing = motion.exit),
            targetOffsetY = { it / 6 },
        ) + fadeOut(tween(motion.quick, easing = motion.exit)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nothingDotMatrixBackground(NoMoneyTheme.isDark)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.xl, vertical = spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.ArrowLeft,
                        contentDescription = "Cerrar",
                        tint = colors.onSurface,
                        size = 16.dp,
                    )
                }
                Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                BasicText(
                    text = title.uppercase(),
                    style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                )
            }

            NothingDottedHorizontalDivider(modifier = Modifier.padding(horizontal = spacing.xl))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.xl, vertical = spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.xl),
                content = content,
            )

            if (bottomBar != null) {
                NothingDottedHorizontalDivider(modifier = Modifier.padding(horizontal = spacing.xl))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xl, vertical = spacing.lg),
                ) {
                    bottomBar()
                }
            }
        }
    }
}
