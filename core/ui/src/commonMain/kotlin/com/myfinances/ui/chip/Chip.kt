package com.myfinances.ui.chip

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * A selectable pill (e.g. category filters, period toggles). Unlike
 * [com.myfinances.ui.badge.StatusBadge], which is always tinted, a chip has
 * exactly two paint states driven by [selected]: an unselected neutral fill
 * or a selected brand fill.
 *
 * [tint] overrides the selected fill (e.g. a category chip that wants its
 * own category color instead of the app's primary). `null` (the default)
 * falls back to [com.myfinances.designsystem.BiyuyoTheme.colors]' `primary`.
 * The unselected fill is never overridable — it is always `surfaceVariant`,
 * matching the design's single neutral pill fill.
 *
 * The selected label color is pure [Color.White], not a theme token — same
 * rationale as [com.myfinances.ui.button.BiyuyoButton]'s `Filled` variant:
 * there is no `onPrimary` token, and the design source (the token sheet and
 * AddEntry's category chips) renders `#fff` on the saturated selected fill in
 * both themes.
 *
 * [style] defaults to [SolidSurfaceStyle], not the ambient
 * [com.myfinances.designsystem.LocalSurfaceStyle] — same reasoning as
 * [com.myfinances.ui.badge.StatusBadge]: a chip's fill is a deliberately
 * opaque, high-contrast surface, not a decorative panel that should follow
 * the screen's glass/solid mode. `style` still makes it switchable for the
 * screens that do want a glass-tinted chip.
 */
@Composable
fun Chip(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    tint: Color? = null,
    style: SurfaceStyle = SolidSurfaceStyle,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val radii = BiyuyoTheme.radii
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = RoundedCornerShape(radii.pill)
    val fillTint = if (selected) tint ?: colors.primary else colors.surfaceVariant
    val contentColor = if (selected) Color.White else colors.onSurfaceVariant

    BasicText(
        text = label,
        modifier = modifier
            .then(style.surfaceModifier(shape, SurfaceRole.Card, tint = fillTint))
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        style = typography.label.copy(color = contentColor),
    )
}

@Preview
@Composable
private fun ChipUnselectedLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        Chip(label = "Groceries", selected = false, onClick = {})
    }
}

@Preview
@Composable
private fun ChipSelectedLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        Chip(label = "Groceries", selected = true, onClick = {})
    }
}

@Preview
@Composable
private fun ChipUnselectedDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        Chip(label = "Groceries", selected = false, onClick = {})
    }
}

@Preview
@Composable
private fun ChipSelectedDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        Chip(label = "Groceries", selected = true, onClick = {})
    }
}

/**
 * Proves `style` actually switches the fill tier, mirroring
 * `StatusBadgeGlassStyledPreview` in [com.myfinances.ui.badge.StatusBadge].
 */
@Preview
@Composable
private fun ChipGlassStyledPreview() {
    BiyuyoTheme(darkTheme = false) {
        Chip(
            label = "Groceries",
            selected = true,
            onClick = {},
            style = BiyuyoTheme.surfaceStyle,
        )
    }
}
