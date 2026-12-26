package com.nomoney.ui.button

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.dimension.NoMoneyOpacity
import com.nomoney.designsystem.dimension.compactGlyphIconSize
import com.nomoney.designsystem.dimension.minimumTouchTargetSize
import com.nomoney.designsystem.surface.SolidSurfaceStyle
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.designsystem.surface.SurfaceStyle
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

private fun ButtonVariant.hasSurface(): Boolean = this != ButtonVariant.Text
private const val DISABLED_ALPHA = NoMoneyOpacity.disabled

/** Slightly taller than the former 54dp CTA for the approved Dot Flow preview. */
private val filledButtonHeight = 60.dp

/**
 * Shared button entry point. A single interaction source drives the real click, the
 * press spring, and its reversible Dot Flow perimeter; Text retains quiet feedback.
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
    compact: Boolean = false,
) {
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val labelStyle = if (compact) typography.caption else typography.body
    val large = variant.hasSurface()
    val shape = if (large) NoMoneyTheme.shapes.pill else NoMoneyTheme.shapes.button
    val paint = buttonPaint(variant, NoMoneyTheme.colors, NoMoneyTheme.semanticColors, tint)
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
    val interactionSource = remember { MutableInteractionSource() }
    var buttonModifier = modifier.alpha(fade)
    if (large) {
        val pressed by interactionSource.collectIsPressedAsState()
        val progress = animateFloatAsState(
            targetValue = if (enabled && pressed) 1f else 0f,
            animationSpec = NoMoneyTheme.motion.press,
            label = "dotFlowPress",
        )
        val fill = requireNotNull(paint.fill)
        // The solid Button role draws a continuous border; a tinted Card does not.
        val fillRole = if (style === SolidSurfaceStyle) SurfaceRole.Card else role
        buttonModifier = buttonModifier
            .graphicsLayer {
                val p = if (enabled) progress.value.coerceIn(0f, 1f) else 0f
                val scale = 1f - 0.015f * p
                scaleX = scale
                scaleY = scale
            }
            .then(style.surfaceModifier(shape, fillRole, tint = fill))
            .dotFlow(
                shape = shape,
                background = fill,
                accent = requireNotNull(paint.dot),
                ink = paint.content,
                secondary = variant == ButtonVariant.Tonal || variant == ButtonVariant.Outlined,
                enabled = enabled,
                progress = progress,
            )
    } else {
        buttonModifier = buttonModifier.pressGrowth(interactionSource)
        if (style !== SolidSurfaceStyle) {
            buttonModifier = buttonModifier.then(style.surfaceModifier(shape, role, tint = null))
        }
    }
    buttonModifier = buttonModifier.clickable(
        enabled = enabled,
        role = Role.Button,
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
    )
    if (large) {
        buttonModifier = buttonModifier.heightIn(min = if (compact) minimumTouchTargetSize else filledButtonHeight)
            .wrapContentHeight(Alignment.CenterVertically)
    }
    buttonModifier = buttonModifier.padding(
        horizontal = if (compact) spacing.sm else spacing.lg,
        vertical = if (large && !compact) spacing.md else spacing.sm,
    )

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
                BasicText(text = label, style = labelStyle.copy(color = paint.content))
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
                style = labelStyle.copy(color = paint.content, textAlign = TextAlign.Center),
            )
        }
    }
}

/** Inline actions share the standard Dot Flow press and disabled behavior. */
@Composable
fun CompactActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tint: Color? = null,
) = NoMoneyButton(
    variant = ButtonVariant.Filled,
    label = label,
    onClick = onClick,
    modifier = modifier,
    leadingIcon = icon,
    enabled = enabled,
    tint = tint,
    compact = true,
)

/**
 * Brand perimeter for ordinary filled actions. The surface role stays [SurfaceRole.Card];
 * primary hero and hand-off actions use [PrimaryCtaButton] instead.
 *
 * [tint] swaps the brand dots for another semantic accent; the label stays neutral.
 * The entry form uses it to show the type being saved. [leadingIcon] puts a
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
 * Quiet neutral secondary action with a dotted perimeter. [style] follows the ambient
 * [com.nomoney.designsystem.LocalSurfaceStyle] — see [NoMoneyButton].
 */
@Composable
fun TonalButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    NoMoneyButton(ButtonVariant.Tonal, label, onClick, enabled, style, leadingIcon = leadingIcon, modifier = modifier)
}

/**
 * A lower-emphasis neutral dotted perimeter, using the ambient surface tier.
 */
@Composable
fun OutlinedButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    // Keep the ambient tier for the neutral Dot Flow surface.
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
