package com.nomoney.ui.button

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.compactGlyphIconSize
import com.nomoney.designsystem.dimension.minimumTouchTargetSize
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.designsystem.surface.SurfaceStyle
import com.nomoney.ui.icon.NoMoneyIcon
import org.jetbrains.compose.ui.tooling.preview.Preview

// `org.jetbrains.compose.ui.tooling.preview.Preview` (imported above) is
// deprecated in favor of an androidx-namespaced replacement, but that
// replacement does not yet resolve on this project's iOS klib targets under
// the current Compose Multiplatform version — only on Android. Switching now
// would silently break `compileKotlinIosArm64`/`compileKotlinIosSimulatorArm64`,
// so every `@Preview` in this file stays on this alias until the androidx one
// is verified multiplatform-complete.

/** Visual height; the surrounding clickable always reserves at least 48dp. */
enum class ButtonSize(val visualHeight: Dp) { Compact(40.dp), Standard(48.dp), Prominent(52.dp) }

/**
 * Large text actions are role-driven and opaque independently of card tier.
 * Existing style/role parameters stay source compatible during consolidation.
 */
@Suppress("UNUSED_PARAMETER")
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
    size: ButtonSize = ButtonSize.Standard,
    captionLabel: Boolean = false,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val shape = NoMoneyTheme.shapes.pill
    val paint = buttonPaint(variant, colors, NoMoneyTheme.semanticColors, tint, enabled)
    val touchTargetSize = minimumTouchTargetSize
    val platformViewConfiguration = LocalViewConfiguration.current
    val buttonViewConfiguration = remember(platformViewConfiguration, touchTargetSize) {
        object : ViewConfiguration by platformViewConfiguration {
            override val minimumTouchTargetSize = DpSize(touchTargetSize, touchTargetSize)
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (enabled && pressed) 1f else 0f,
        animationSpec = NoMoneyTheme.motion.press,
        label = "monochromePress",
    )
    val drawnHeight = size.visualHeight
    val extraTouch = ((touchTargetSize - drawnHeight) / 2).coerceAtLeast(0.dp)
    var visual = Modifier
        .heightIn(min = drawnHeight)
        .graphicsLayer {
            val p = if (enabled) progress.coerceIn(0f, 1f) else 0f
            scaleX = 1f - .018f * p
            scaleY = scaleX
        }
    val fill = pressedButtonFill(paint, if (enabled) progress else 0f)
    if (fill != null) visual = visual.background(fill, shape)
    paint.dot?.let { signal ->
        visual = visual.drawBehind {
            val inset = 15.dp.toPx().coerceAtMost(this.size.width / 4)
            val radius = 2.5.dp.toPx()
            drawCircle(signal, radius, Offset(inset, center.y))
            drawCircle(signal, radius, Offset(this.size.width - inset, center.y))
        }
    }
    // Content never overlaps the two LEDs, even with an icon or wrapping text.
    visual = visual.padding(
        horizontal = if (variant == ButtonVariant.Filled) 27.dp else spacing.sm,
        vertical = spacing.sm,
    )
    CompositionLocalProvider(LocalViewConfiguration provides buttonViewConfiguration) {
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = touchTargetSize, minHeight = touchTargetSize)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
                .padding(vertical = extraTouch),
            propagateMinConstraints = true,
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = visual,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    NoMoneyIcon(icon = leadingIcon, contentDescription = null, tint = paint.content, size = compactGlyphIconSize)
                }
                BasicText(
                    text = label,
                    style = (if (captionLabel) typography.caption else if (size == ButtonSize.Compact) typography.monoLabel else typography.body)
                        .copy(color = paint.content, textAlign = TextAlign.Center),
                )
            }
        }
    }
}

/**
 * The local shared-UI consolidation already uses this API for inline utilities.
 * The existing label/onClick/modifier/icon/enabled/tint arguments stay compatible.
 * A compact button is neutral by default; opt into primary or destructive only
 * where the action's meaning requires it, not based on a transaction color.
 */
@Composable
fun CompactActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tint: Color? = null,
    role: CompactActionRole = CompactActionRole.Secondary,
) = NoMoneyButton(
    variant = compactButtonVariant(role),
    label = label,
    onClick = onClick,
    modifier = modifier,
    leadingIcon = icon,
    enabled = enabled,
    tint = tint,
    size = ButtonSize.Compact,
    captionLabel = true,
)

/**
 * Monochrome primary action. Prominent form and onboarding actions use [PrimaryCtaButton].
 *
 * [tint] is retained for source compatibility; financial direction never changes the primary action color. [leadingIcon] puts a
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
    size: ButtonSize = ButtonSize.Standard,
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
        size = size,
    )
}

/**
 * Prominent primary action for a form or onboarding step; the same paint as FilledButton.
 */
@Composable
fun PrimaryCtaButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.Prominent,
    leadingIcon: ImageVector? = null,
) {
    NoMoneyButton(
        variant = ButtonVariant.Filled,
        label = label,
        onClick = onClick,
        enabled = enabled,
        style = style,
        role = SurfaceRole.Button,
        leadingIcon = leadingIcon,
        modifier = modifier,
        size = size,
    )
}

/**
 * Quiet neutral secondary action.
 */
@Composable
fun TonalButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.Standard,
) {
    NoMoneyButton(ButtonVariant.Tonal, label, onClick, enabled, style, leadingIcon = leadingIcon, modifier = modifier, size = size)
}

/**
 * Compatibility alias for a neutral secondary action; no border.
 */
@Composable
fun OutlinedButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.Standard,
) {
    // Compatibility alias; both neutral variants deliberately share the same paint.
    NoMoneyButton(ButtonVariant.Outlined, label, onClick, enabled, LocalSurfaceStyle.current, modifier = modifier, size = size)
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
    size: ButtonSize = ButtonSize.Standard,
) {
    // Text actions have no container in any surface tier.
    NoMoneyButton(
        variant = ButtonVariant.Text,
        label = label,
        onClick = onClick,
        enabled = enabled,
        style = LocalSurfaceStyle.current,
        tint = tint,
        leadingIcon = leadingIcon,
        modifier = modifier,
        size = size,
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
            // Legacy style argument must not alter role contrast.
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
    size: ButtonSize = ButtonSize.Standard,
    leadingIcon: ImageVector? = null,
) {
    NoMoneyButton(ButtonVariant.Destructive, label, onClick, enabled, style, leadingIcon = leadingIcon, modifier = modifier, size = size)
}

/** Compact primary action for list headers, without expanding the 48dp touch target. */
@Composable
fun HeaderCreatePill(
    label: String = "Crear",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: SurfaceStyle = LocalSurfaceStyle.current,
) {
    NoMoneyButton(
        variant = ButtonVariant.Filled,
        label = label.uppercase(),
        onClick = onClick,
        style = style,
        modifier = modifier,
        size = ButtonSize.Compact,
    )
}
