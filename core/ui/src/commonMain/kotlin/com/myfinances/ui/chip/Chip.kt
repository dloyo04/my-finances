package com.myfinances.ui.chip

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.ui.color.onColorFor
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
 * The unselected fill is not overridable: on the solid tier it is always
 * `surfaceVariant`, matching the design's single neutral pill fill, and on a
 * glass tier it is left clear so the pill reads as plain glass. Only the
 * selected chip ever carries a hue.
 *
 * The selected label color comes from [onColorFor] rather than a fixed
 * [Color.White]. There is no `onPrimary` token, and white is the right answer
 * for the app's own saturated `primary` — but [tint] lets a caller pass a
 * category color light enough to need a near-black label instead, so the
 * decision is made from the fill's measured luminance, not assumed.
 *
 * [style] follows the ambient [com.myfinances.designsystem.LocalSurfaceStyle].
 * A selected chip composites through [SurfaceRole.Selection], whose heavier
 * wash keeps the brand fill saturated on glass instead of letting the backdrop
 * bleed through it.
 */
@Composable
fun Chip(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    tint: Color? = null,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = BiyuyoTheme.shapes.pill
    val onGlass = style !== SolidSurfaceStyle
    val selectedTint = tint ?: colors.primary
    // Unselected chips stay a plain glass/neutral pill; only the selected one
    // takes a tint, through the heavier [SurfaceRole.Selection] wash.
    val fillTint = when {
        selected -> selectedTint
        onGlass -> null
        else -> colors.surfaceVariant
    }
    val role = if (selected) SurfaceRole.Selection else SurfaceRole.Card
    val contentColor = if (selected) onColorFor(selectedTint) else colors.onSurfaceVariant

    BasicText(
        text = label,
        modifier = modifier
            .then(style.surfaceModifier(shape, role, tint = fillTint))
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
