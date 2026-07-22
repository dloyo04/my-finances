package com.myfinances.ui.badge

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * A small pill-shaped status label (e.g. "Pending", "Overdue"). Surface-
 * bearing — unlike buttons — because it sits directly on a screen background
 * rather than inside a containing card.
 */
@Composable
fun StatusBadge(
    text: String,
    tint: Color? = null,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val radii = BiyuyoTheme.radii
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val shape = RoundedCornerShape(radii.pill)
    val contentColor = tint ?: colors.primary

    BasicText(
        text = text,
        modifier = modifier
            .then(style.surfaceModifier(shape, SurfaceRole.Card))
            .padding(horizontal = spacing.md, vertical = spacing.xs),
        style = typography.label.copy(color = contentColor),
    )
}

@Preview
@Composable
private fun StatusBadgeNullTintLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        StatusBadge(text = "Pending")
    }
}

@Preview
@Composable
private fun StatusBadgeNullTintDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        StatusBadge(text = "Pending")
    }
}

@Preview
@Composable
private fun StatusBadgeExplicitTintLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        StatusBadge(text = "Overdue", tint = Color(0xFFE0654F))
    }
}

@Preview
@Composable
private fun StatusBadgeExplicitTintDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        StatusBadge(text = "Overdue", tint = Color(0xFFF0987F))
    }
}
