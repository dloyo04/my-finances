package com.myfinances.ui.field

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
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
 * [label] is always rendered, never a placeholder that disappears on focus. A
 * label that vanishes once you start typing takes the question with it, and a
 * form where you can no longer tell what a half-filled field was asking is the
 * usual reason people abandon one.
 *
 * [isError] recolors the label and the supporting text; it never disables the
 * field. A user who cannot edit a field cannot fix its error either.
 *
 * [supportingText] carries the hint or the error message — the caller decides
 * which, because only it knows what went wrong.
 */
@Composable
fun BiyuyoTextField(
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
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val destructive = BiyuyoTheme.semanticColors.destructive.fg

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        BasicText(
            text = label,
            style = typography.caption.copy(
                color = if (isError) destructive else colors.onSurfaceVariant,
            ),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(style.surfaceModifier(BiyuyoTheme.shapes.input, SurfaceRole.Card))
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
                    color = if (isError) destructive else colors.onSurface3,
                ),
            )
        }
    }
}

@Preview
@Composable
private fun BiyuyoTextFieldEmptyLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        BiyuyoTextField(
            value = "",
            onValueChange = {},
            label = "Nombre de la cuenta",
            placeholder = "Cuenta corriente",
        )
    }
}

@Preview
@Composable
private fun BiyuyoTextFieldFilledDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        BiyuyoTextField(
            value = "1.240,50",
            onValueChange = {},
            label = "Saldo inicial",
            supportingText = "Podés ajustarlo más adelante",
            keyboardType = KeyboardType.Decimal,
        )
    }
}

@Preview
@Composable
private fun BiyuyoTextFieldErrorLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        BiyuyoTextField(
            value = "mil pesos",
            onValueChange = {},
            label = "Saldo inicial",
            supportingText = "Escribí solo números",
            isError = true,
            keyboardType = KeyboardType.Decimal,
        )
    }
}

/** Proves `style` still overrides the ambient tier, as elsewhere in the kit. */
@Preview
@Composable
private fun BiyuyoTextFieldSolidStyledPreview() {
    BiyuyoTheme(darkTheme = false) {
        BiyuyoTextField(
            value = "",
            onValueChange = {},
            label = "Nombre de la cuenta",
            style = SolidSurfaceStyle,
        )
    }
}
