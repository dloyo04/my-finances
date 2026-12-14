package com.nomoney.ui.modal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.nomoney.designsystem.NoMoneyTheme

/**
 * The test tag every overlay in this package tags its scrim with —
 * [NoMoneyBottomSheet], [NoMoneyConfirmDialog] and [NoMoneyAlertDialog] — so a
 * behavior test can find and tap it without depending on a content
 * description string that a future locale change would break.
 */
const val ModalScrimTestTag = "nomoney_modal_scrim"

/**
 * The full-screen dimming layer both modal primitives share.
 *
 * `internal`: no feature module reaches for a scrim on its own — it only
 * ever appears as part of [NoMoneyBottomSheet] or [NoMoneyConfirmDialog], the
 * same "component owns its own supporting pieces" shape as
 * `com.nomoney.designsystem.surface.topEdgeHighlight`.
 *
 * Fades in/out with [NoMoneyTheme.motion.quick] rather than the sheet's own
 * `standard` duration: the scrim is a supporting cue, not the focal point of
 * the transition, so it settles first and lets the sheet or dialog content
 * carry the motion.
 */
@Composable
internal fun ModalScrim(visible: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val motion = NoMoneyTheme.motion
    val interactionSource = remember { MutableInteractionSource() }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(motion.quick, easing = motion.enter)),
        exit = fadeOut(tween(motion.quick, easing = motion.exit)),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NoMoneyTheme.colors.scrim)
                .testTag(ModalScrimTestTag)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }
}
