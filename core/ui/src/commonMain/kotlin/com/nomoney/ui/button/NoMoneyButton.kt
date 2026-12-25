package com.nomoney.ui.button

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.color.NoMoneyColors
import com.nomoney.designsystem.dimension.NoMoneyOpacity
import com.nomoney.designsystem.color.NoMoneySemanticColors
import com.nomoney.designsystem.dimension.compactGlyphIconSize
import com.nomoney.designsystem.dimension.minimumTouchTargetSize
import com.nomoney.designsystem.surface.SolidSurfaceStyle
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.designsystem.surface.SurfaceStyle
import com.nomoney.designsystem.surface.surfaceBorderWidth
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.motion.pressGrowth
import org.jetbrains.compose.ui.tooling.preview.Preview

// `org.jetbrains.compose.ui.tooling.preview.Preview` (imported above) is
// deprecated in favor of an androidx-namespaced replacement, but that
// replacement does not yet resolve on this project's iOS klib targets under
// the current Compose Multiplatform version — only on Android. Switching now
// would silently break `compileKotlinIosArm64`/`compileKotlinIosSimulatorArm64`,
// so every `@Preview` in this file stays on this alias until the androidx one
// is verified multiplatform-complete.

/**
 * The paint delta between the four visual button variants — everything
 * else (layout, padding, shape, disabled handling) is shared in
 * [NoMoneyButton]. `internal`: feature code calls a named public wrapper,
 * never this enum directly. [FilledButton] and [PrimaryCtaButton] intentionally
 * share [ButtonVariant.Filled] while selecting different surface roles.
 */
internal enum class ButtonVariant { Filled, Tonal, Destructive, Outlined, Text }

/**
 * One variant's border and label colors. The fill itself is resolved
 * separately by [fillTint] + the injected [SurfaceStyle]: `Filled`/`Tonal`
 * have a surface fill to switch, `Outlined`/`Text` never do.
 */
internal data class ButtonPaint(val border: Color?, val content: Color)

/**
 * Resolves [variant]'s [ButtonPaint] from theme tokens only — no new colors,
 * no `:shared:*`, no material3. Filled always reads its label from the fill's
 * own luminance via [onColorFor]: Button now shares Card's 0.90-0.92 glass
 * tint exactly (see `glassTintAlpha`/`tintOverlayAlpha`), so the rendered
 * fill sits close enough to opaque [NoMoneyColors.primary] that the same
 * adaptive contrast holds on solid, translucent, and every glass tier alike —
 * unlike the earlier dedicated, weaker CTA wash (0.18, then 0.75), which was
 * too clear for primary contrast to read and needed [NoMoneyColors.onSurface]
 * as a fallback.
 *
 * [tint] is the one colour a caller may bring: it replaces primary as a Filled
 * button's fill (so the label is read from the tint's own luminance, not
 * primary's) and becomes a Text button's label colour. The other variants have
 * a fixed identity and ignore it.
 */
internal fun buttonPaint(
    variant: ButtonVariant,
    role: SurfaceRole,
    colors: NoMoneyColors,
    semanticColors: NoMoneySemanticColors,
    onGlass: Boolean,
    tint: Color? = null,
): ButtonPaint =
    when (variant) {
        ButtonVariant.Filled -> ButtonPaint(border = null, content = onColorFor(tint ?: colors.primary))

        // The one variant that DOES spend a color on its label, because the
        // fill it sits on is not a surface role and `onSurface` would fail
        // against it. Resolved through `onColorFor` for the same reason Filled
        // is: the destructive red is dark in light theme and light in dark, so
        // a fixed white would be unreadable in one of them.
        ButtonVariant.Destructive ->
            ButtonPaint(border = null, content = onColorFor(semanticColors.destructive.fg))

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
        ButtonVariant.Text -> ButtonPaint(border = null, content = tint ?: colors.onSurface)
    }

/**
 * The fill tint [Filled]/[Tonal] hand to [SurfaceStyle.surfaceModifier], or
 * `null` for [Outlined]/[Text] (which have no fill — see [NoMoneyButton]).
 * Filled always passes primary unless the caller brought a [tint]; the selected
 * surface role decides whether it becomes an opaque fill or a glass tint.
 */
internal fun buttonFillTint(
    variant: ButtonVariant,
    colors: NoMoneyColors,
    semanticColors: NoMoneySemanticColors,
    tint: Color?,
): Color? =
    when (variant) {
        ButtonVariant.Filled -> (tint ?: colors.primary).copy(alpha = 0.70f)
        ButtonVariant.Tonal -> colors.surfaceVariant.copy(alpha = 0.70f)
        ButtonVariant.Destructive -> semanticColors.destructive.fg.copy(alpha = 0.70f)
        ButtonVariant.Outlined, ButtonVariant.Text -> null
    }

/** Filled, Tonal and Destructive draw a surface fill; Outlined and Text never do. */
private fun ButtonVariant.hasSurface(): Boolean =
    this == ButtonVariant.Filled || this == ButtonVariant.Tonal || this == ButtonVariant.Destructive

/** See [NoMoneyOpacity.disabled], which this was promoted into once the switch wanted it too. */
private const val DISABLED_ALPHA = NoMoneyOpacity.disabled

/**
 * The filled/tonal pill's own minimum height, measured from `Onboarding.dc.html`
 * (every primary CTA in that reference — "Empezar", "Continuar", "Crear cuenta",
 * "Ir a mi dashboard" — is `height:54px`). Off the 6-step spacing scale, so it
 * stays a calibrated constant with this KDoc rather than a token, same
 * precedent as `NoMoneyRadii.card`. `Outlined`/`Text` do NOT get it: the
 * reference's own "Saltar por ahora" skip link is a plain, shorter tap target
 * (46px), not a pill, so only [ButtonVariant.hasSurface] variants take it.
 */
private val filledButtonHeight = 54.dp

/**
 * Shared implementation the named public button composables delegate to.
 *
 * [style] only matters for `Filled`/`Tonal`: they route their fill through
 * [SurfaceStyle.surfaceModifier], so a caller can switch a button's fill
 * between the opaque and glass tiers. `Outlined`/`Text` never draw a fill,
 * so they ignore it entirely.
 *
 * Defaults to [com.nomoney.designsystem.LocalSurfaceStyle.current]: a
 * screen declares its tier once through `NoMoneyTheme(surfaceStyle = ...)` and
 * the whole kit follows, instead of every call site repeating the same value.
 * A button that must stay opaque regardless of the screen passes
 * `style = SolidSurfaceStyle` explicitly.
 *
 * Primary CTA emphasis stays consistent across tiers: Button uses an opaque
 * primary fill on solid, and the same 0.90-0.92 primary wash as Card on
 * translucent, basic-glass, and full-glass tiers — strong enough that
 * [buttonPaint]'s adaptive primary contrast label reads correctly on every
 * tier alike. Ordinary Filled actions keep their established primary contrast
 * through the Card role.
 *
 * Disabled state fades the whole rendered button — fill, border and label —
 * with a single [Modifier.alpha] rather than per-color alpha multiplication:
 * the fill is no longer a plain color this function owns (it is whatever
 * [style] draws), so there is no single background color left to fade in
 * isolation.
 */
@Composable
internal fun NoMoneyButton(
    variant: ButtonVariant,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    role: SurfaceRole = SurfaceRole.Card,
    tint: Color? = null,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val shape = NoMoneyTheme.shapes.button
    // A button is "on glass" whenever it is drawn on any tier other than the
    // opaque solid default. It also selects CTA foreground contrast: clear
    // glass uses onSurface, while the opaque fallback keeps adaptive primary
    // contrast without exposing a glass-tier dependency.
    val onGlass = style !== SolidSurfaceStyle
    val paint = buttonPaint(
        variant = variant,
        role = role,
        colors = NoMoneyTheme.colors,
        semanticColors = NoMoneyTheme.semanticColors,
        onGlass = onGlass,
        tint = tint,
    )
    val fillTint = buttonFillTint(variant, NoMoneyTheme.colors, NoMoneyTheme.semanticColors, tint)
    val fade = if (enabled) 1f else DISABLED_ALPHA
    val platformViewConfiguration = LocalViewConfiguration.current
    val touchTargetSize = minimumTouchTargetSize
    val buttonViewConfiguration: ViewConfiguration = remember(platformViewConfiguration, touchTargetSize) {
        object : ViewConfiguration by platformViewConfiguration {
            override val minimumTouchTargetSize: DpSize = DpSize(
                width = touchTargetSize,
                height = touchTargetSize,
            )
        }
    }

    // The press scale is driven off the SAME `MutableInteractionSource` that
    // `clickable` reports into, rather than a hand-rolled `awaitEachGesture`:
    // that way the animation follows the real press lifecycle, including a
    // cancelled gesture (finger dragged off the button) which a manual
    // down/up pair silently gets wrong.
    val interactionSource = remember { MutableInteractionSource() }

    // Applied OUTSIDE the surface modifier so the fill, border and label scale
    // as one piece. On the glass tier the backdrop is sampled inside this
    // layer, so scaling magnifies the refraction along with everything else —
    // tolerable for a momentary press, and part of why the growth stays small.
    // The formal fix is a per-tier transform hook on `SurfaceStyle` (glass
    // wants `drawBackdrop`'s own `layerBlock`), which is a change to a public
    // contract and belongs in the shell slice, not here.
    var buttonModifier = modifier
        .alpha(fade)
        .pressGrowth(interactionSource)

    // On glass, EVERY variant draws the clear glass pill — a fill-less
    // Outlined/Text button over a busy refracted backdrop is illegible, and
    // the pill is what anchors it visually. On solid, Outlined/Text keep
    // their fill-less design unchanged.
    if (variant.hasSurface() || onGlass) {
        buttonModifier = buttonModifier.then(style.surfaceModifier(shape, role, tint = fillTint))
    }

    if (paint.border != null) {
        buttonModifier = buttonModifier.border(
            width = surfaceBorderWidth,
            color = paint.border,
            shape = shape,
        )
    }

    buttonModifier = buttonModifier
        .clickable(
            enabled = enabled,
            role = Role.Button,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
    if (variant.hasSurface()) {
        buttonModifier = buttonModifier
            .heightIn(min = filledButtonHeight)
            .wrapContentHeight(Alignment.CenterVertically)
    }
    buttonModifier = buttonModifier.padding(horizontal = spacing.lg, vertical = spacing.sm)

    CompositionLocalProvider(LocalViewConfiguration provides buttonViewConfiguration) {
        if (leadingIcon != null) {
            // The glyph and the label read as one piece, so they sit in a row on
            // the button's own modifier. A label-only button keeps the bare
            // text below, exactly as it always drew.
            Row(
                modifier = buttonModifier,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoMoneyIcon(
                    icon = leadingIcon,
                    contentDescription = null,
                    tint = paint.content,
                    size = compactGlyphIconSize,
                )
                BasicText(text = label, style = typography.body.copy(color = paint.content))
            }
        } else {
            BasicText(
                text = label,
                modifier = buttonModifier,
                // Centred, because the label IS the button: this is a bare
                // `BasicText` with the fill and padding on its own modifier, so a
                // caller that stretches it — `weight(1f)` in a dialog's action row,
                // `fillMaxWidth` on a form's save button — stretches the TEXT, and
                // a Start-aligned label then sits against the left padding with
                // empty fill trailing it. A no-op wherever the button hugs its
                // content, which is every other call site in the kit.
                style = typography.body.copy(color = paint.content, textAlign = TextAlign.Center),
            )
        }
    }
}

/**
 * Brand fill for ordinary filled actions. The surface role stays [SurfaceRole.Card];
 * primary hero and hand-off actions use [PrimaryCtaButton] instead.
 *
 * [tint] swaps the brand fill for another colour, and the label follows that
 * colour's own contrast rather than primary's. The entry form uses it to paint
 * its save button in the colour of the type being saved. [leadingIcon] puts a
 * glyph before the label, in the same colour as the label.
 */
@Composable
fun FilledButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    tint: Color? = null,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    NoMoneyButton(
        variant = ButtonVariant.Filled,
        label = label,
        onClick = onClick,
        enabled = enabled,
        style = style,
        role = SurfaceRole.Card,
        tint = tint,
        leadingIcon = leadingIcon,
        modifier = modifier,
    )
}

/**
 * Tier-neutral primary call to action. It reuses the shared button primitive,
 * shape, interaction source, press motion, and primary tint while requesting
 * [SurfaceRole.Button] so the active surface tier owns all rendering.
 */
@Composable
fun PrimaryCtaButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    NoMoneyButton(
        variant = ButtonVariant.Filled,
        label = label,
        onClick = onClick,
        enabled = enabled,
        style = style,
        role = SurfaceRole.Button,
        modifier = modifier,
    )
}

/**
 * Soft-fill secondary action. [style] follows the ambient
 * [com.nomoney.designsystem.LocalSurfaceStyle] — see [NoMoneyButton].
 */
@Composable
fun TonalButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    NoMoneyButton(ButtonVariant.Tonal, label, onClick, enabled, style, modifier = modifier)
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
    NoMoneyButton(ButtonVariant.Outlined, label, onClick, enabled, LocalSurfaceStyle.current, modifier = modifier)
}

/**
 * No fill, no border — the lowest-emphasis action. No `style` parameter:
 * there is no fill here to switch between surface tiers.
 *
 * [tint] colours the label and the [leadingIcon] when the caller wants the
 * action to carry a hue (the entry form's secondary save takes the type
 * colour); without it the label stays neutral.
 */
@Composable
fun TextButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color? = null,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    // Same ambient-following rationale as [OutlinedButton].
    NoMoneyButton(
        variant = ButtonVariant.Text,
        label = label,
        onClick = onClick,
        enabled = enabled,
        style = LocalSurfaceStyle.current,
        tint = tint,
        leadingIcon = leadingIcon,
        modifier = modifier,
    )
}

@Preview
@Composable
private fun ButtonVariantsLightPreview() {
    NoMoneyTheme(darkTheme = false) {
        Column {
            FilledButton(label = "Continue", onClick = {})
            TonalButton(label = "Continue", onClick = {})
            OutlinedButton(label = "Continue", onClick = {})
            TextButton(label = "Continue", onClick = {})
            // Same variant, glass-tinted fill: proves `style` actually
            // switches the fill tier rather than being an inert parameter.
            FilledButton(label = "Continue", onClick = {}, style = NoMoneyTheme.surfaceStyle)
        }
    }
}

@Preview
@Composable
private fun ButtonVariantsDarkPreview() {
    NoMoneyTheme(darkTheme = true) {
        Column {
            FilledButton(label = "Continue", onClick = {})
            TonalButton(label = "Continue", onClick = {})
            OutlinedButton(label = "Continue", onClick = {})
            TextButton(label = "Continue", onClick = {})
            FilledButton(label = "Continue", onClick = {}, style = NoMoneyTheme.surfaceStyle)
        }
    }
}

/**
 * The action that destroys something: archive, remove, cancel a template.
 *
 * A variant rather than a [FilledButton] the caller recolors, because the
 * colour IS the meaning here and a call site free to choose it will eventually
 * choose wrong. Pairs with [TonalButton] as the neutral half of a two-action
 * dialog — see [com.nomoney.ui.modal.NoMoneyAlertDialog].
 *
 * The label still has to say what will happen ("Archivar", "Quitar"), never
 * "Aceptar": the red is a second channel, not the only one, same rule the rest
 * of the kit follows for semantic colour.
 */
@Composable
fun DestructiveButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
) {
    NoMoneyButton(ButtonVariant.Destructive, label, onClick, enabled, style, modifier = modifier)
}

/**
 * Discrete neutral top-bar pill for entity creation ("NUEVA", "NUEVO") on management screens.
 * Intentionally avoids Signal Red and the `+` glyph so it never competes visually with the
 * bottom dock's center transaction `+` FAB.
 */
@Composable
fun HeaderCreatePill(
    label: String = "Crear",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: SurfaceStyle = LocalSurfaceStyle.current,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val shape = NoMoneyTheme.shapes.pill

    BasicText(
        text = label.uppercase(),
        modifier = modifier
            .then(style.surfaceModifier(shape, SurfaceRole.Button, tint = colors.primary))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        style = typography.monoLabel.copy(color = onColorFor(colors.primary)),
    )
}
