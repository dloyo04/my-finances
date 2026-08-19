package com.myfinances.ui.modal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.ui.button.DestructiveButton
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.button.TonalButton
import com.myfinances.ui.icon.BiyuyoIcon

/**
 * The icon badge above the title, transcribed from the reference dialogs: a 52
 * circle holding a 26 glyph. Off the token scale in both figures, so a
 * calibration with this note rather than a rounding into `radii`/icon sizes.
 */
private val alertIconBadgeSize: Dp = 52.dp
private val alertIconGlyphSize: Dp = 26.dp

/** The dialog never grows past this, even on a tablet — transcribed `max-width: 300px`. */
private val alertMaxWidth: Dp = 300.dp

/**
 * What an alert is FOR, which decides both the icon badge's tint and which
 * button paints the confirming action.
 *
 * A tone rather than two colour parameters: passing colours would put the
 * decision at the call site, and nine screens choosing their own reds is how a
 * palette stops meaning anything.
 */
enum class AlertTone {
    /** Nothing is lost. Used by acknowledgements and by plain confirmations. */
    Neutral,

    /**
     * Reversible but consequential — archiving something the user can restore.
     * Resolves to the palette's amber, which is currently the `adjustment`
     * role: the theme has exactly one amber, and this is the second thing that
     * needs it. If a dedicated `caution` role is ever added, it swaps here and
     * nowhere else.
     */
    Caution,

    /** Not reversible. The confirming action becomes a [DestructiveButton]. */
    Destructive,
}

/**
 * A centered alert: an icon badge, a title, a message, and one or two actions
 * side by side.
 *
 * A DIFFERENT component from [BiyuyoConfirmDialog], not a variant of it. That
 * one is left-aligned with its icon inline beside the title and its actions
 * pushed right; this one is a centered column with the icon above the title
 * and actions that split the width evenly. Six reference screens use this
 * shape, so it is the more common of the two rather than a special case.
 *
 * [cancelLabel] is what separates the two jobs this does. With a cancel, it is
 * a confirmation and [onDismiss] is a real choice. Without one it is an
 * ACKNOWLEDGEMENT — "that is your only active account", "this category belongs
 * to the system" — where there is nothing to decide and a cancel button would
 * invent a decision. Both still dismiss on the scrim.
 */
@Composable
fun BiyuyoAlertDialog(
    visible: Boolean,
    icon: ImageVector,
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    cancelLabel: String? = null,
    tone: AlertTone = AlertTone.Neutral,
    style: SurfaceStyle = LocalSurfaceStyle.current,
) {
    val motion = BiyuyoTheme.motion
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val semanticColors = BiyuyoTheme.semanticColors

    val badgeContent = when (tone) {
        AlertTone.Neutral -> colors.primary
        AlertTone.Caution -> semanticColors.adjustment.fg
        AlertTone.Destructive -> semanticColors.destructive.fg
    }
    val badgeFill = when (tone) {
        AlertTone.Neutral -> colors.primarySoft
        AlertTone.Caution -> semanticColors.adjustment.bg ?: colors.surfaceVariant
        // `destructive` deliberately carries no background of its own — it is
        // an ink role — so the badge borrows the expense tint, the palette's
        // one red ground.
        AlertTone.Destructive -> semanticColors.expense.bg ?: colors.surfaceVariant
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ModalScrim(visible = visible, onDismiss = onDismiss)

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(motion.quick, easing = motion.enter)) +
                scaleIn(tween(motion.quick, easing = motion.enter), initialScale = motion.modalEnterScale),
            exit = fadeOut(tween(motion.quick, easing = motion.exit)) +
                scaleOut(tween(motion.quick, easing = motion.exit), targetScale = motion.modalEnterScale),
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = spacing.xl)
                    .widthIn(max = alertMaxWidth)
                    .then(style.surfaceModifier(BiyuyoTheme.shapes.card, SurfaceRole.Modal))
                    .padding(spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                AlertIconBadge(icon = icon, content = badgeContent, fill = badgeFill)

                BasicText(
                    text = title,
                    modifier = Modifier.padding(top = spacing.sm),
                    style = typography.title.copy(color = colors.onSurface, textAlign = TextAlign.Center),
                )
                BasicText(
                    text = message,
                    style = typography.body.copy(
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    ),
                )

                // Equal weights, so the two actions split the width rather than
                // sizing to their labels — a short "No" beside a long
                // "Cancelar plantilla" would otherwise read as the lesser
                // choice purely because it is smaller.
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    if (cancelLabel != null) {
                        TonalButton(
                            label = cancelLabel,
                            onClick = onDismiss,
                            style = style,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (tone == AlertTone.Destructive) {
                        DestructiveButton(
                            label = confirmLabel,
                            onClick = onConfirm,
                            style = style,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        FilledButton(
                            label = confirmLabel,
                            onClick = onConfirm,
                            style = style,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertIconBadge(icon: ImageVector, content: Color, fill: Color) {
    Box(
        modifier = Modifier.size(alertIconBadgeSize).background(fill, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        BiyuyoIcon(
            icon = icon,
            contentDescription = null,
            tint = content,
            size = alertIconGlyphSize,
        )
    }
}
