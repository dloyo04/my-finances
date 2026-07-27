package com.myfinances.ui.button

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.ui.color.onColorFor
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
 * There is no `onPrimary` token in
 * [com.myfinances.designsystem.color.BiyuyoColors] to read a label color from,
 * so `Filled` derives one from the fill's own luminance instead of hardcoding
 * the white the design source happens to show over today's dark primary.
 */
@Composable
private fun buttonPaint(variant: ButtonVariant): ButtonPaint {
    val colors = BiyuyoTheme.colors
    return when (variant) {
        // The brand color lives in the FILL, never in the label. `onColorFor`
        // picks the label from the fill's own luminance rather than hardcoding
        // white, which would break in any theme whose `primary` is light.
        ButtonVariant.Filled -> ButtonPaint(border = null, content = onColorFor(colors.primary))
        // Labels stay neutral across the secondary variants: with Filled
        // already spending the brand hue, tinting every secondary label too
        // puts the accent on roughly every control on screen and the 60-30-10
        // split collapses, so nothing reads as primary.
        //
        // Outlined's BORDER is the one exception. A hairline is a fraction of a
        // label's ink, so it marks the variant as brand-aligned without
        // competing for attention the way colored text does.
        ButtonVariant.Tonal -> ButtonPaint(border = null, content = colors.onSurface)
        ButtonVariant.Outlined -> ButtonPaint(border = colors.primary, content = colors.onSurface)
        ButtonVariant.Text -> ButtonPaint(border = null, content = colors.onSurface)
    }
}

/**
 * The fill tint [Filled]/[Tonal] hand to [SurfaceStyle.surfaceModifier], or
 * `null` for [Outlined]/[Text] (which have no fill — see [BiyuyoButton]).
 *
 * [Filled] keeps its brand tint on glass as well as solid. It used to drop the
 * tint on glass and let a brand-colored label carry the emphasis instead, but
 * that leaves the primary action with no fill of its own — and it only worked
 * while the label was allowed to be green.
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

/** Filled and Tonal draw a surface fill; Outlined and Text never do. */
private fun ButtonVariant.hasSurface(): Boolean =
    this == ButtonVariant.Filled || this == ButtonVariant.Tonal

/**
 * The disabled-state fade applied uniformly to fill, border, and label.
 * 0.55 rather than the classic 0.4: over a glass surface on a busy backdrop
 * a 0.4 fade makes the whole button vanish instead of reading as disabled.
 */
private const val DISABLED_ALPHA = 0.55f

private val buttonBorderWidth = 1.dp

/**
 * How much wider a button gets while held, matching the backdrop tutorial's
 * interactive example: `(width + 16dp) / width`.
 *
 * A FIXED dp growth, not a fixed ratio, and that is the whole trick. A small
 * button swells proportionally more than a wide bar, so the press reads as the
 * same physical push regardless of the control's size — a constant ratio makes
 * big elements lurch and small ones barely move. It also GROWS rather than
 * shrinks: the surface rises toward the finger instead of retreating from it.
 */
private val pressGrowth = 16.dp

/**
 * The press spring, matching the backdrop tutorial's interactive example:
 * under-damped (0.5) so the release overshoots slightly and settles, which is
 * what makes the control feel physical rather than merely resized.
 */
private val pressSpring = spring<Float>(
    dampingRatio = 0.5f,
    stiffness = 300f,
    visibilityThreshold = 0.001f,
)

/**
 * Shared implementation the four public button composables delegate to.
 *
 * [style] only matters for `Filled`/`Tonal`: they route their fill through
 * [SurfaceStyle.surfaceModifier], so a caller can switch a button's fill
 * between the opaque and glass tiers. `Outlined`/`Text` never draw a fill,
 * so they ignore it entirely.
 *
 * Defaults to [com.myfinances.designsystem.LocalSurfaceStyle.current]: a
 * screen declares its tier once through `BiyuyoTheme(surfaceStyle = ...)` and
 * the whole kit follows, instead of every call site repeating the same value.
 * A button that must stay opaque regardless of the screen passes
 * `style = SolidSurfaceStyle` explicitly.
 *
 * A call to action does still need to read as emphatic on glass, and it does:
 * `Filled` keeps its brand tint on both tiers, and on glass every variant
 * gains the clear glass pill (see below) so even `Text` stays legible over a
 * refracted backdrop.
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
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = BiyuyoTheme.shapes.button
    // A button is "on glass" whenever it is drawn on any tier other than the
    // opaque solid default — that is the signal to switch to the clear-glass
    // pill + brand-colored label treatment. (Spike heuristic; the formal
    // answer is a dedicated `SurfaceRole.Button` in the slice-3 shell.)
    val onGlass = style !== SolidSurfaceStyle
    val paint = buttonPaint(variant)
    val tint = fillTint(variant)
    val fade = if (enabled) 1f else DISABLED_ALPHA

    // The press scale is driven off the SAME `MutableInteractionSource` that
    // `clickable` reports into, rather than a hand-rolled `awaitEachGesture`:
    // that way the animation follows the real press lifecycle, including a
    // cancelled gesture (finger dragged off the button) which a manual
    // down/up pair silently gets wrong.
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = pressSpring,
        label = "buttonPressProgress",
    )

    // Applied OUTSIDE the surface modifier so the fill, border and label scale
    // as one piece. On the glass tier the backdrop is sampled inside this
    // layer, so scaling magnifies the refraction along with everything else —
    // tolerable for a momentary press, and part of why the growth stays small.
    // The formal fix is a per-tier transform hook on `SurfaceStyle` (glass
    // wants `drawBackdrop`'s own `layerBlock`), which is a change to a public
    // contract and belongs in the shell slice, not here.
    var buttonModifier = modifier
        .alpha(fade)
        .graphicsLayer {
            // Resolved here rather than up in composition because the growth is
            // relative to the button's MEASURED width, which only exists at
            // draw time.
            if (size.width > 0f) {
                val maxScale = (size.width + pressGrowth.toPx()) / size.width
                val scale = lerp(1f, maxScale, pressProgress)
                scaleX = scale
                scaleY = scale
            }
        }

    // On glass, EVERY variant draws the clear glass pill — a fill-less
    // Outlined/Text button over a busy refracted backdrop is illegible, and
    // the pill is what anchors it visually. On solid, Outlined/Text keep
    // their fill-less design unchanged.
    if (variant.hasSurface() || onGlass) {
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
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
        .padding(horizontal = spacing.lg, vertical = spacing.sm)

    BasicText(
        text = label,
        modifier = buttonModifier,
        style = typography.body.copy(color = paint.content),
    )
}

/**
 * Brand fill — the primary call to action. [style] follows the ambient
 * [com.myfinances.designsystem.LocalSurfaceStyle]; pass `SolidSurfaceStyle` to
 * force an opaque fill on a glass screen. See [BiyuyoButton].
 */
@Composable
fun FilledButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    BiyuyoButton(ButtonVariant.Filled, label, onClick, enabled, style, modifier)
}

/**
 * Soft-fill secondary action. [style] follows the ambient
 * [com.myfinances.designsystem.LocalSurfaceStyle] — see [BiyuyoButton].
 */
@Composable
fun TonalButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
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
    // No `style` parameter to forward, so the ambient tier is read here: on
    // solid it stays fill-less as designed, and on a glass screen it picks up
    // the clear glass pill it needs to stay legible.
    BiyuyoButton(ButtonVariant.Outlined, label, onClick, enabled, LocalSurfaceStyle.current, modifier)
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
    // Same ambient-following rationale as [OutlinedButton].
    BiyuyoButton(ButtonVariant.Text, label, onClick, enabled, LocalSurfaceStyle.current, modifier)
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
