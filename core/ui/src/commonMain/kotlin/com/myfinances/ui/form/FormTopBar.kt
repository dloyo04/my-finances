package com.myfinances.ui.form

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CheckCircle
import com.adamglin.phosphoricons.regular.X
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.BiyuyoColors
import com.myfinances.designsystem.dimension.barActionIconSize
import com.myfinances.designsystem.dimension.minimumTouchTargetSize
import com.myfinances.ui.button.IconActionButton

/**
 * The bar's own horizontal padding, transcribed from both edit reference
 * screens' `8px 14px`. 14 is off the 6-step spacing scale and is this bar's
 * own internal padding — its contract, not a caller's guess.
 */
private val topBarHorizontalPadding: Dp = 14.dp

/**
 * The check reads a touch smaller than the cross beside it, and deliberately
 * so: the reference draws a filled circle glyph against a bare stroke, and at
 * equal sizes the filled one looks the heavier of the two. Its own constant
 * rather than a token because nothing else in the kit wants it.
 */
private val saveGlyphSize: Dp = 24.dp

/**
 * The save glyph's tint as a pure function of validity, so the mapping is
 * testable without rendering a frame — see `FormTopBarPaintTest`. The
 * `animateColorAsState` call below only ever animates BETWEEN these two
 * values.
 *
 * [saveTint] only replaces the READY colour. An invalid form stays dimmed
 * whatever the caller asked for, so a tint can never make a form that cannot
 * be saved yet look as though it can.
 */
internal fun formTopBarSaveTint(saveEnabled: Boolean, colors: BiyuyoColors, saveTint: Color? = null): Color =
    if (saveEnabled) saveTint ?: colors.primary else colors.onSurface3

/**
 * The top bar shared by both entity edit screens:
 * close-title-save, transcribed from `CategoriaEdit.dc.html` and
 * `FuenteIngresoEdit.dc.html`.
 *
 * [onClose] is required and [onSave] is optional, deliberately asymmetric: a
 * form must always be leavable, and a screen with no top save affordance is
 * representable while one with no exit is not.
 *
 * The save affordance is ALWAYS present once [onSave] is given — it changes
 * TINT via [saveEnabled], never presence. This is a deliberate departure from
 * `EditTransactionScreen`'s private top bar, which fades the whole glyph in
 * and out: a control that vanishes gives the user nothing to aim at, while a
 * dimmed one that stays put says "this is the save button, and it is not
 * ready" — and it matches both reference screens, which draw the check at all
 * times. That screen is NOT migrated to this component here — a genuine third
 * call site, but the two bars differ in alignment, in whether the affordance
 * appears or merely re-tints, and in which colour role it takes; unifying
 * them would restyle a shipped screen blind, inside an unrelated change.
 *
 * [saveTint] is the colour the check takes once the form is valid, primary when
 * omitted. The entry form passes the colour of the type being saved.
 *
 * [closeContentDescription] and [saveContentDescription] have no default, the
 * same convention [SwatchPickerRow.nameFor] and [IconPickerGrid.nameFor] use:
 * only the caller knows what is being closed or saved.
 */
@Composable
fun FormTopBar(
    title: String,
    onClose: () -> Unit,
    closeContentDescription: String,
    modifier: Modifier = Modifier,
    onSave: (() -> Unit)? = null,
    saveEnabled: Boolean = false,
    saveContentDescription: String? = null,
    saveTint: Color? = null,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val motion = BiyuyoTheme.motion

    val saveGlyphTint by animateColorAsState(
        targetValue = formTopBarSaveTint(saveEnabled, colors, saveTint),
        animationSpec = tween(motion.quick, easing = motion.enter),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = spacing.sm, horizontal = topBarHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The kit's own bare icon button rather than a hand-rolled clickable
        // box: it already carries the press flourish and the button role, and
        // the touch target is pinned to the token here because a bar slot has
        // a fixed width to hold.
        IconActionButton(
            icon = PhosphorIcons.Regular.X,
            contentDescription = closeContentDescription,
            onClick = onClose,
            size = barActionIconSize,
            modifier = Modifier.size(minimumTouchTargetSize),
            tint = colors.onSurfaceVariant,
        )

        // A title can change because the user did something (the entry form retitles itself when
        // the type is switched), so it fades between the two texts instead of swapping. The slot
        // keeps its width, so there is no size to animate.
        AnimatedContent(
            targetState = title,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                ContentTransform(
                    targetContentEnter = fadeIn(tween(motion.quick, easing = motion.enter)),
                    initialContentExit = fadeOut(tween(motion.quick, easing = motion.exit)),
                    sizeTransform = null,
                )
            },
            label = "FormTopBarTitle",
        ) { shownTitle ->
            BasicText(
                text = shownTitle,
                style = typography.title.copy(color = colors.onSurface),
            )
        }

        if (onSave != null) {
            // Fails loudly rather than announcing an empty string: a save
            // affordance nobody can name is unreachable to anything that
            // cannot see the check, and a blank name looks like a working
            // button in every screenshot. The two parameters are separate
            // because only the pair is meaningful, and the type system has no
            // way to say so.
            IconActionButton(
                icon = PhosphorIcons.Regular.CheckCircle,
                contentDescription = requireNotNull(saveContentDescription) {
                    "FormTopBar: onSave was given without a saveContentDescription to name it"
                },
                onClick = onSave,
                size = saveGlyphSize,
                modifier = Modifier.size(minimumTouchTargetSize),
                tint = saveGlyphTint,
            )
        } else {
            Box(modifier = Modifier.size(minimumTouchTargetSize))
        }
    }
}
