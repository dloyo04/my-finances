package com.myfinances.ui.badge

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.SemanticColors
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * A tiny amount of tracking added to the uppercase label, matching the
 * design's pill treatment. A calibration constant, not a design token — the
 * token sheet does not pin an exact value; `0.5.sp` (roughly 4% of
 * [com.myfinances.designsystem.typography.BiyuyoTypography.label]'s 13sp)
 * reads as "slightly spaced" without the label wrapping in the pill's tight
 * padding.
 */
private val badgeLetterSpacing = 0.5.sp

/**
 * A solid tinted status pill (e.g. "Activo", "Pausado", "Cancelado"). Unlike
 * [com.myfinances.ui.button.BiyuyoButton], the badge's text color is not a
 * fixed per-variant paint — it comes from the same [SemanticColors] pair as
 * the fill, so label and container are always drawn from one semantic
 * source and never drift apart.
 *
 * The design's "never color alone" rule is satisfied by the text label
 * itself, not by this component: a badge is never rendered as a bare color
 * swatch, so no extra icon or shape differentiator is needed here.
 *
 * [style] defaults to [SolidSurfaceStyle], not the ambient
 * [com.myfinances.designsystem.LocalSurfaceStyle] — same reasoning as
 * [com.myfinances.ui.button.BiyuyoButton]: a status pill's tinted fill is a
 * deliberately opaque, high-contrast surface, not a decorative panel that
 * should follow the screen's glass/solid mode. `style` still makes it
 * switchable for the screens that do want a glass-tinted badge.
 *
 * A null [SemanticColors.bg] (e.g. `adjustment`, which the design never
 * renders as a filled chip) is passed straight through as `tint = null`, so
 * [SolidSurfaceStyle] falls back to its own neutral fill instead of a
 * transparent one.
 */
@Composable
fun StatusBadge(
    text: String,
    colors: SemanticColors,
    style: SurfaceStyle = SolidSurfaceStyle,
    modifier: Modifier = Modifier,
) {
    val radii = BiyuyoTheme.radii
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = RoundedCornerShape(radii.pill)

    BasicText(
        text = text.uppercase(),
        modifier = modifier
            .then(style.surfaceModifier(shape, SurfaceRole.Card, tint = colors.bg))
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        style = typography.label.copy(color = colors.fg, letterSpacing = badgeLetterSpacing),
    )
}

@Preview
@Composable
private fun StatusBadgeIncomeLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        StatusBadge(text = "Activo", colors = BiyuyoTheme.semanticColors.income)
    }
}

@Preview
@Composable
private fun StatusBadgeIncomeDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        StatusBadge(text = "Activo", colors = BiyuyoTheme.semanticColors.income)
    }
}

@Preview
@Composable
private fun StatusBadgeExpenseLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        StatusBadge(text = "Vencido", colors = BiyuyoTheme.semanticColors.expense)
    }
}

@Preview
@Composable
private fun StatusBadgeTransferLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        StatusBadge(text = "Transferencia", colors = BiyuyoTheme.semanticColors.transfer)
    }
}

/**
 * Proves `style` actually switches the fill tier, mirroring
 * `ButtonVariantsLightPreview`'s equivalent glass-tinted variant in
 * [com.myfinances.ui.button.BiyuyoButton].
 */
@Preview
@Composable
private fun StatusBadgeGlassStyledPreview() {
    BiyuyoTheme(darkTheme = false) {
        StatusBadge(
            text = "Activo",
            colors = BiyuyoTheme.semanticColors.income,
            style = BiyuyoTheme.surfaceStyle,
        )
    }
}
