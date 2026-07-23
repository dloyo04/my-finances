package com.myfinances.ui.button

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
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

/**
 * One variant's border and label colors. The fill itself is resolved
 * separately by [fillTint] + the injected [SurfaceStyle]: `Filled`/`Tonal`
 * have a surface fill to switch, `Outlined`/`Text` never do.
 */
private data class ButtonPaint(val border: Color?, val content: Color)

/**
 * Resolves [variant]'s [ButtonPaint] from theme tokens only — no new colors,
 * no `:shared:*`, no material3.
 *
 * `Filled`'s label is pure [Color.White], not a theme token: there is no
 * `onPrimary` token in [com.myfinances.designsystem.color.BiyuyoColors], and
 * the design source (the AddEntry CTA and the token-sheet demo) renders `#fff`
 * on the opaque primary fill in both themes — white is the design's
 * on-primary text for a saturated fill, not a derived approximation.
 */
@Composable
private fun buttonPaint(variant: ButtonVariant): ButtonPaint {
    val colors = BiyuyoTheme.colors
    return when (variant) {
        ButtonVariant.Filled -> ButtonPaint(border = null, content = Color.White)
        ButtonVariant.Tonal -> ButtonPaint(border = null, content = colors.primary)
        ButtonVariant.Outlined -> ButtonPaint(border = colors.primary, content = colors.primary)
        ButtonVariant.Text -> ButtonPaint(border = null, content = colors.primary)
    }
}

/**
 * The fill tint [Filled]/[Tonal] hand to [SurfaceStyle.surfaceModifier], or
 * `null` for [Outlined]/[Text] (which have no fill — see [BiyuyoButton]).
 */
@Composable
private fun fillTint(variant: ButtonVariant): Color? {
    val colors = BiyuyoTheme.colors
    return when (variant) {
        ButtonVariant.Filled -> colors.primary
        ButtonVariant.Tonal -> colors.surfaceVariant
        ButtonVariant.Outlined, ButtonVariant.Text -> null
    }
}

/** The disabled-state fade applied uniformly to fill, border, and label. */
private const val DISABLED_ALPHA = 0.4f

private val buttonBorderWidth = 1.dp

/**
 * Shared implementation the four public button composables delegate to.
 *
 * [style] only matters for `Filled`/`Tonal`: they route their fill through
 * [SurfaceStyle.surfaceModifier], so a caller can switch a button's fill
 * between the opaque and glass tiers. `Outlined`/`Text` never draw a fill,
 * so they ignore it entirely.
 *
 * Defaults to [SolidSurfaceStyle], NOT [com.myfinances.designsystem.LocalSurfaceStyle.current]:
 * a button is a call to action, not a passive container, and must read as an
 * opaque brand-colored (or tonal) fill even inside a screen whose ambient
 * `BiyuyoTheme` ran with the translucent tier — the app-wide default. A
 * caller that explicitly wants a glass-tinted button passes
 * `style = BiyuyoTheme.surfaceStyle` (the ambient tier, translucent unless
 * that screen's `BiyuyoTheme` overrides it) — the internal translucent
 * implementation itself is not visible outside `:core:designsystem`; every
 * existing no-arg call site keeps today's opaque rendering unchanged.
 *
 * Disabled state fades the whole rendered button — fill, border and label —
 * with a single [Modifier.alpha] rather than per-color alpha multiplication:
 * the fill is no longer a plain color this function owns (it is whatever
 * [style] draws), so there is no single background color left to fade in
 * isolation.
 */
@Composable
internal fun BiyuyoButton(
    variant: ButtonVariant,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = SolidSurfaceStyle,
    modifier: Modifier = Modifier,
) {
    val radii = BiyuyoTheme.radii
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = RoundedCornerShape(radii.button)
    val paint = buttonPaint(variant)
    val tint = fillTint(variant)
    val fade = if (enabled) 1f else DISABLED_ALPHA

    var buttonModifier = modifier.alpha(fade)

    if (tint != null) {
        buttonModifier = buttonModifier.then(style.surfaceModifier(shape, SurfaceRole.Card, tint = tint))
    }

    if (paint.border != null) {
        buttonModifier = buttonModifier.border(
            width = buttonBorderWidth,
            color = paint.border,
            shape = shape,
        )
    }

    buttonModifier = buttonModifier
        .clickable(enabled = enabled, onClick = onClick)
        .padding(horizontal = spacing.lg, vertical = spacing.sm)

    BasicText(
        text = label,
        modifier = buttonModifier,
        style = typography.body.copy(color = paint.content),
    )
}

/**
 * Opaque brand fill — the primary call to action. [style] defaults to
 * [SolidSurfaceStyle], not the ambient
 * [com.myfinances.designsystem.LocalSurfaceStyle] — see [BiyuyoButton] for
 * why.
 */
@Composable
fun FilledButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = SolidSurfaceStyle,
    modifier: Modifier = Modifier,
) {
    BiyuyoButton(ButtonVariant.Filled, label, onClick, enabled, style, modifier)
}

/**
 * Soft-fill secondary action. [style] defaults to [SolidSurfaceStyle], not
 * the ambient [com.myfinances.designsystem.LocalSurfaceStyle] — see
 * [BiyuyoButton] for why.
 */
@Composable
fun TonalButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = SolidSurfaceStyle,
    modifier: Modifier = Modifier,
) {
    BiyuyoButton(ButtonVariant.Tonal, label, onClick, enabled, style, modifier)
}

/**
 * Border-only, transparent fill — a lower-emphasis alternative. No `style`
 * parameter: there is no fill here to switch between surface tiers.
 */
@Composable
fun OutlinedButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    BiyuyoButton(ButtonVariant.Outlined, label, onClick, enabled, modifier = modifier)
}

/**
 * No fill, no border — the lowest-emphasis action. No `style` parameter:
 * there is no fill here to switch between surface tiers.
 */
@Composable
fun TextButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    BiyuyoButton(ButtonVariant.Text, label, onClick, enabled, modifier = modifier)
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
            // Same variant, glass-tinted fill: proves `style` actually
            // switches the fill tier rather than being an inert parameter.
            FilledButton(label = "Continue", onClick = {}, style = BiyuyoTheme.surfaceStyle)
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
            FilledButton(label = "Continue", onClick = {}, style = BiyuyoTheme.surfaceStyle)
        }
    }
}
