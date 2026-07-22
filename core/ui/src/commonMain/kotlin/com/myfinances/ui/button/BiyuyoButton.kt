package com.myfinances.ui.button

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import org.jetbrains.compose.ui.tooling.preview.Preview

// `org.jetbrains.compose.ui.tooling.preview.Preview` (imported above) is
// deprecated in favor of an androidx-namespaced replacement, but that
// replacement does not yet resolve on this project's iOS klib targets under
// the current Compose Multiplatform version — only on Android. Switching now
// would silently break `compileKotlinIosArm64`/`compileKotlinIosSimulatorArm64`,
// so every `@Preview` in this file stays on this alias until the androidx one
// is verified multiplatform-complete.

/**
 * The paint delta between the four public button composables — everything
 * else (layout, padding, shape, disabled handling) is shared in
 * [BiyuyoButton]. `internal`: feature code always calls one of the four
 * named public wrappers, never this enum directly.
 */
internal enum class ButtonVariant { Filled, Tonal, Outlined, Text }

/** One variant's resolved fill / border / label colors. */
private data class ButtonPaint(val background: Color, val border: Color?, val content: Color)

/**
 * Resolves [variant]'s [ButtonPaint] from theme tokens only — no new colors,
 * no `:shared:*`, no material3. There is no `onPrimary` token in
 * [com.myfinances.designsystem.color.BiyuyoColors], so filled buttons borrow
 * `colors.background` as their label color: in both themes it sits at the
 * opposite brightness extreme from `colors.primary` (near-white on the dark
 * light-theme green, near-black on the light dark-theme green), giving
 * contrast without inventing a token this slice was not asked to add.
 */
@Composable
private fun buttonPaint(variant: ButtonVariant): ButtonPaint {
    val colors = BiyuyoTheme.colors
    return when (variant) {
        ButtonVariant.Filled -> ButtonPaint(
            background = colors.primary,
            border = null,
            content = colors.background,
        )

        ButtonVariant.Tonal -> ButtonPaint(
            background = colors.surfaceVariant,
            border = null,
            content = colors.primary,
        )

        ButtonVariant.Outlined -> ButtonPaint(
            background = Color.Transparent,
            border = colors.primary,
            content = colors.primary,
        )

        ButtonVariant.Text -> ButtonPaint(
            background = Color.Transparent,
            border = null,
            content = colors.primary,
        )
    }
}

/** The disabled-state fade applied uniformly to fill, border, and label. */
private const val DISABLED_ALPHA = 0.4f

private val buttonBorderWidth = 1.dp

/**
 * Shared implementation the four public button composables delegate to.
 * Deliberately has NO `style: SurfaceStyle` parameter: a filled button's
 * fill is a deliberate opaque brand color, never a translucent glass tier —
 * unlike the surface-bearing atoms in sibling packages (e.g. [com.myfinances.ui.badge.StatusBadge]).
 */
@Composable
internal fun BiyuyoButton(
    variant: ButtonVariant,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val radii = BiyuyoTheme.radii
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = RoundedCornerShape(radii.button)
    val paint = buttonPaint(variant)
    val fade = if (enabled) 1f else DISABLED_ALPHA

    var buttonModifier = modifier
        .background(paint.background.copy(alpha = paint.background.alpha * fade), shape)

    if (paint.border != null) {
        buttonModifier = buttonModifier.border(
            width = buttonBorderWidth,
            color = paint.border.copy(alpha = paint.border.alpha * fade),
            shape = shape,
        )
    }

    buttonModifier = buttonModifier
        .clickable(enabled = enabled, onClick = onClick)
        .padding(horizontal = spacing.lg, vertical = spacing.sm)

    BasicText(
        text = label,
        modifier = buttonModifier,
        style = typography.body.copy(color = paint.content.copy(alpha = paint.content.alpha * fade)),
    )
}

/** Opaque brand fill — the primary call to action. */
@Composable
fun FilledButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    BiyuyoButton(ButtonVariant.Filled, label, onClick, enabled, modifier)
}

/** Soft-fill secondary action. */
@Composable
fun TonalButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    BiyuyoButton(ButtonVariant.Tonal, label, onClick, enabled, modifier)
}

/** Border-only, transparent fill — a lower-emphasis alternative. */
@Composable
fun OutlinedButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    BiyuyoButton(ButtonVariant.Outlined, label, onClick, enabled, modifier)
}

/** No fill, no border — the lowest-emphasis action. */
@Composable
fun TextButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    BiyuyoButton(ButtonVariant.Text, label, onClick, enabled, modifier)
}

@Preview
@Composable
private fun ButtonVariantsLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        Column {
            FilledButton(label = "Continue", onClick = {})
            TonalButton(label = "Continue", onClick = {})
            OutlinedButton(label = "Continue", onClick = {})
            TextButton(label = "Continue", onClick = {})
        }
    }
}

@Preview
@Composable
private fun ButtonVariantsDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        Column {
            FilledButton(label = "Continue", onClick = {})
            TonalButton(label = "Continue", onClick = {})
            OutlinedButton(label = "Continue", onClick = {})
            TextButton(label = "Continue", onClick = {})
        }
    }
}
