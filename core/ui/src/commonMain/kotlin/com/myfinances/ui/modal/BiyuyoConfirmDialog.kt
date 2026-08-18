package com.myfinances.ui.modal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.dimension.smallGlyphIconSize
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.button.TextButton
import com.myfinances.ui.icon.BiyuyoIcon

/**
 * How much the dialog scales in from, matching the sheet's own "arrive fast
 * then settle" motion without a full slide (a centered dialog has no travel
 * axis to slide along).
 */
private const val dialogEnterScale = 0.92f

/**
 * The `core/ui` confirm dialog primitive (design decision D1 — see the design
 * doc for the full mechanism note). Same in-composition overlay contract as
 * [BiyuyoBottomSheet]: no platform [androidx.compose.ui.window.Dialog]
 * window, no `BackHandler`, [visible] hoisted by the caller.
 *
 * Confirm/cancel are [FilledButton]/[TextButton] — the existing kit's
 * variants, not new primitives (AGENTS.md's reuse-before-hand-rolling rule).
 * [destructive] does not invent a third button paint: it adds
 * [BiyuyoSemanticIcons.destructive] beside the title, the same "icon carries
 * meaning, not color alone" channel the rest of the kit already uses for
 * semantic roles.
 */
@Composable
fun BiyuyoConfirmDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    style: SurfaceStyle = LocalSurfaceStyle.current,
) {
    val motion = BiyuyoTheme.motion
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ModalScrim(visible = visible, onDismiss = onDismiss)

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(motion.quick, easing = motion.enter)) +
                scaleIn(tween(motion.quick, easing = motion.enter), initialScale = dialogEnterScale),
            exit = fadeOut(tween(motion.quick, easing = motion.exit)) +
                scaleOut(tween(motion.quick, easing = motion.exit), targetScale = dialogEnterScale),
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = spacing.xl)
                    .then(style.surfaceModifier(BiyuyoTheme.shapes.card, SurfaceRole.Modal))
                    .padding(spacing.lg),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (destructive) {
                        BiyuyoIcon(
                            icon = BiyuyoSemanticIcons.destructive,
                            contentDescription = null,
                            tint = BiyuyoTheme.semanticColors.expense.fg,
                            size = smallGlyphIconSize,
                        )
                    }
                    BasicText(text = title, style = typography.title)
                }

                BasicText(
                    text = message,
                    modifier = Modifier.padding(top = spacing.sm),
                    style = typography.body,
                )

                // Centered, not top-aligned: [FilledButton] reserves a minimum
                // height that the fill-less [TextButton] does not, so aligning
                // the two by their top edges leaves the confirm action hanging
                // below its neighbour. The gap is the row's to space, not the
                // confirm button's to pad — a start padding on one child sizes
                // that child, which is why the shadow it carries then reads as
                // touching the cancel label.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = spacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(label = cancelLabel, onClick = onDismiss)
                    FilledButton(label = confirmLabel, onClick = onConfirm)
                }
            }
        }
    }
}
