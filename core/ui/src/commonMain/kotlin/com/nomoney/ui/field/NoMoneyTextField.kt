package com.nomoney.ui.field

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.surface.SolidSurfaceStyle
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.designsystem.surface.SurfaceStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.nomoney.ui.button.NoMoneyButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * The kit's single-line text input.
 *
 * Built on `BasicTextField` from `compose.foundation`, because this kit takes no
 * material3 dependency. That has one consequence worth stating: foundation's
 * field draws NO container of its own, so the surface, the shape and the label
 * are this component's job rather than a theme's.
 *
 * [label] is always the field's ACCESSIBLE NAME, and by default it is drawn
 * too — never as a placeholder that disappears on focus. A label that vanishes
 * once you start typing takes the question with it, and a form where you can no
 * longer tell what a half-filled field was asking is the usual reason people
 * abandon one. [showLabel] only stops it being DRAWN, for the caller that has
 * already drawn the same question as a section heading; the name stays either
 * way.
 *
 * [isError] recolors the label and the supporting text; it never disables the
 * field. A user who cannot edit a field cannot fix its error either.
 *
 * [supportingText] carries the hint or the error message — the caller decides
 * which, because only it knows what went wrong.
 *
 * VERIFIED, no change needed: the reference forms draw a 1.5px hairline
 * around this field. `style.surfaceModifier(shapes.input, SurfaceRole.Card)`
 * already draws one — `.border(profile.borderWidth, profile.borderColor,
 * shape)` runs unconditionally for every [SurfaceRole.Card] surface, at
 * `colors.outline` (solid tier, untinted) or the glass border colour
 * (translucent tier). The width is the kit-wide `surfaceBorderWidth` (1.dp),
 * not 1.5px — the same class of deviation as this component's own padding
 * (12/8 rather than the reference's 15/13): the border is shared furniture
 * across every Card surface in the kit, not a per-component value to
 * special-case for one screen.
 */
@Composable
fun NoMoneyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    /**
     * Whether [label] is DRAWN. It is always the field's accessible name
     * either way — a caller that draws its own heading above the field (via
     * `FormSectionLabel`) still has to tell the field what it asks for, or
     * the box becomes unreachable to anything that cannot see that heading.
     */
    showLabel: Boolean = true,
    /**
     * Whether the field REFUSES input, rather than merely discarding it.
     *
     * A locked field that still takes focus and still shows a caret invites
     * the user to type and then silently throws the typing away, which reads
     * as the app being broken rather than as the field being locked. It stays
     * focusable and readable — a value you cannot select is a value you cannot
     * copy — it just does not change.
     */
    readOnly: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val motion = NoMoneyTheme.motion
    val typography = NoMoneyTheme.typography
    val destructive = NoMoneyTheme.semanticColors.destructive.fg
    // A field turning red is a user-triggered state change like any other: the
    // error arrives because of something they just typed, so it fades in rather
    // than flashing. Both readouts share one spec so they never disagree.
    val errorSpec = tween<Color>(motion.quick, easing = motion.enter)
    val labelColor by animateColorAsState(
        if (isError) destructive else colors.onSurfaceVariant,
        errorSpec,
    )
    val supportingColor by animateColorAsState(
        if (isError) destructive else colors.onSurface3,
        errorSpec,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        if (showLabel) {
            BasicText(
                text = label,
                style = typography.caption.copy(
                    color = labelColor,
                ),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(style.surfaceModifier(NoMoneyTheme.shapes.input, SurfaceRole.Card))
                .padding(horizontal = spacing.md, vertical = spacing.sm),
        ) {
            // The placeholder is drawn UNDER the field rather than passed to it:
            // foundation's `BasicTextField` has no placeholder parameter, and
            // stuffing the hint into `value` would report it back through
            // `onValueChange` as if the user had typed it.
            if (placeholder != null && value.isEmpty()) {
                BasicText(
                    text = placeholder,
                    style = typography.body.copy(color = colors.onSurface3),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                // The label is drawn as a sibling `BasicText`, which leaves the
                // field itself with NO accessible name — a screen reader would
                // announce an editable box without saying what it asks for.
                // Naming it here is the only place that can fix it, since the
                // caller passes the label as text, not as semantics.
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = label },
                readOnly = readOnly,
                visualTransformation = visualTransformation,
                textStyle = typography.body.copy(color = colors.onSurface),
                singleLine = true,
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = imeAction,
                ),
            )
        }

        if (supportingText != null) {
            BasicText(
                text = supportingText,
                style = typography.caption.copy(
                    color = supportingColor,
                ),
            )
        }
    }
}

@Preview
@Composable
private fun NoMoneyTextFieldEmptyLightPreview() {
    NoMoneyTheme(darkTheme = false) {
        NoMoneyTextField(
            value = "",
            onValueChange = {},
            label = "Nombre de la cuenta",
            placeholder = "Cuenta corriente",
        )
    }
}

@Preview
@Composable
private fun NoMoneyTextFieldFilledDarkPreview() {
    NoMoneyTheme(darkTheme = true) {
        NoMoneyTextField(
            value = "1.240,50",
            onValueChange = {},
            label = "Saldo inicial",
            supportingText = "Puedes ajustarlo más adelante",
            keyboardType = KeyboardType.Decimal,
        )
    }
}

@Preview
@Composable
private fun NoMoneyTextFieldErrorLightPreview() {
    NoMoneyTheme(darkTheme = false) {
        NoMoneyTextField(
            value = "mil pesos",
            onValueChange = {},
            label = "Saldo inicial",
            supportingText = "Ingresa solo números",
            isError = true,
            keyboardType = KeyboardType.Decimal,
        )
    }
}

/** Proves `style` still overrides the ambient tier, as elsewhere in the kit. */
@Preview
@Composable
private fun NoMoneyTextFieldSolidStyledPreview() {
    NoMoneyTheme(darkTheme = false) {
        NoMoneyTextField(
            value = "",
            onValueChange = {},
            label = "Nombre de la cuenta",
            style = SolidSurfaceStyle,
        )
    }
}
