package com.myfinances.ui.icon

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * The default glyph size. A calibration constant rather than a token, for the
 * same reason [com.myfinances.ui.entry.EntryRow]'s tile size is: the token
 * sheet pins no icon scale. 18dp reads correctly inside that row's 34dp tile
 * (roughly the 0.5 ratio Phosphor's own docs use) and is the size every
 * current caller wants.
 */
private val defaultIconSize: Dp = 18.dp

/**
 * Draws an [ImageVector] tinted to a single color.
 *
 * This exists because `core/ui` deliberately takes no dependency on
 * material3, so there is no `Icon` composable to lean on — `Image` plus a
 * [ColorFilter.tint] is the foundation-only equivalent. Icons arrive as
 * [ImageVector]s from [BiyuyoSemanticIcons] (or any Phosphor weight the caller
 * names), so this component resolves nothing: it only paints what it is handed,
 * matching the kit's "caller decides, component lays out" split.
 *
 * [contentDescription] is required, not optional. These glyphs are the design's
 * non-color channel for meaning, so an undescribed one is invisible to a screen
 * reader and the "never color alone" rule silently degrades back to color
 * alone. Pass `null` ONLY when the icon is decorative and the meaning is
 * already carried by adjacent text — which is why the parameter has no default.
 */
@Composable
fun BiyuyoIcon(
    icon: ImageVector,
    contentDescription: String?,
    tint: Color = BiyuyoTheme.colors.onSurface,
    size: Dp = defaultIconSize,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = rememberVectorPainter(icon),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

@Preview
@Composable
private fun BiyuyoIconSemanticRolesLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        BiyuyoIcon(
            icon = BiyuyoSemanticIcons.income,
            contentDescription = "Ingreso",
            tint = BiyuyoTheme.semanticColors.income.fg,
        )
    }
}

@Preview
@Composable
private fun BiyuyoIconSemanticRolesDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        BiyuyoIcon(
            icon = BiyuyoSemanticIcons.expense,
            contentDescription = "Gasto",
            tint = BiyuyoTheme.semanticColors.expense.fg,
        )
    }
}
