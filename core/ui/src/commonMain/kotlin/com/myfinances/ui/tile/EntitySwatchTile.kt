package com.myfinances.ui.tile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.designsystem.color.tint
import com.myfinances.ui.icon.BiyuyoIcon

/**
 * The subject tile's radius, transcribed from the edit screens: 14. It matches
 * `radii.input` by coincidence of number, not of role — a text field's corner
 * and a preview tile's corner answer to different drawings, and borrowing one
 * for the other would couple them into moving together.
 */
private val subjectTileRadius: Dp = 14.dp

/**
 * The nested tile's radius, transcribed from the category tree's child rows: 9.
 * A step down from `radii.iconTile` with no token of its own, because nothing
 * else in the product draws a tile at this size yet.
 */
private val nestedTileRadius: Dp = 9.dp

/**
 * The three measurements a swatch tile is drawn from, kept together because
 * they only ever change as a set — a tile scaled without its radius and glyph
 * stops looking like the same object.
 */
data class EntityTileMetrics(
    val size: Dp,
    val radius: Dp,
    val glyph: Dp,
)

/**
 * The sizes [EntitySwatchTile] is drawn at, one per role it plays.
 *
 * Resolved through the theme rather than declared as constants so the one
 * radius that already HAS a token uses it. The remaining two are calibrations,
 * documented above where they are declared.
 */
object EntityTiles {

    /** The tile on an edit screen's live preview, where it is the screen's subject. */
    val subject: EntityTileMetrics
        @Composable @ReadOnlyComposable
        get() = EntityTileMetrics(size = 46.dp, radius = subjectTileRadius, glyph = 23.dp)

    /** The tile on a top-level list row. */
    val row: EntityTileMetrics
        @Composable @ReadOnlyComposable
        get() = EntityTileMetrics(size = 34.dp, radius = BiyuyoTheme.radii.iconTile, glyph = 17.dp)

    /** The tile on an indented child row, a step down from [row]. */
    val nestedRow: EntityTileMetrics
        @Composable @ReadOnlyComposable
        get() = EntityTileMetrics(size = 30.dp, radius = nestedTileRadius, glyph = 15.dp)
}

/**
 * An entity's colour and glyph as one rounded tile: the swatch's tint as the
 * ground, the swatch itself as the ink.
 *
 * Every list and every edit screen in the design identifies a category, an
 * account or an income source this way, at one of the sizes in [EntityTiles].
 * Extracted once the preview row and the category tree both wanted it — the
 * design rules' own second-call-site clause, applied to a shape rather than to
 * a number.
 *
 * [contentDescription] is null by default because the tile almost always sits
 * beside the entity's name, and a screen reader announcing the colour before
 * the name it belongs to is noise. Pass one only where the tile stands alone.
 */
@Composable
fun EntitySwatchTile(
    icon: ImageVector,
    swatch: EntitySwatch,
    modifier: Modifier = Modifier,
    metrics: EntityTileMetrics = EntityTiles.row,
    contentDescription: String? = null,
) {
    Box(
        modifier = modifier
            .size(metrics.size)
            .background(swatch.tint(), RoundedCornerShape(metrics.radius)),
        contentAlignment = Alignment.Center,
    ) {
        BiyuyoIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = swatch.swatch,
            size = metrics.glyph,
        )
    }
}
