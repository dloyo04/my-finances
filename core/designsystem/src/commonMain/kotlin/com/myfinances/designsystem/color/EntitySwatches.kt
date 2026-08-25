package com.myfinances.designsystem.color

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.BiyuyoTheme

/**
 * One of the 8 colors a user-tagged entity can be given — a decorative,
 * user-chosen tag, not a semantic role like [BiyuyoSemanticColors].
 *
 * Shared by every entity the user names and colors themselves: income sources,
 * categories, and savings goals all draw from THIS list, and the reference
 * screens (`FuenteIngresoEdit`, `CategoriaEdit`, `MetaAhorroDetalle`) render
 * the identical eight, down to the hex. Goals offer a six-color subset of it
 * rather than a different set, so a subset is a filter over this list and never
 * a second table.
 *
 * [key] is what the domain actually persists — a plain string, not an index, so
 * the mapping round-trips by NAME across app versions rather than by list
 * position. Reordering this list is therefore safe; renaming a key is not.
 *
 * [swatch] stays the same value in both themes: the reference renders the
 * picker's own circles and the selected preview's icon tint identically in
 * light and dark, and only the tile it sits ON adapts ([bgLight]/[bgDark]).
 */
data class EntitySwatch(
    val key: String,
    val swatch: Color,
    val bgLight: Color,
    val bgDark: Color,
)

val entitySwatches: List<EntitySwatch> = listOf(
    EntitySwatch("green", Color(0xFF1F6F54), Color(0xFFDCF2E7), Color(0xFF163828)),
    EntitySwatch("red", Color(0xFFB3241A), Color(0xFFFBE4E1), Color(0xFF3A1F1C)),
    EntitySwatch("amber", Color(0xFFC79118), Color(0xFFF7EFD9), Color(0xFF332711)),
    EntitySwatch("blue", Color(0xFF2F6FE0), Color(0xFFE1EAFB), Color(0xFF1B2A45)),
    EntitySwatch("purple", Color(0xFF7D4FC9), Color(0xFFECE2F9), Color(0xFF2C2140)),
    EntitySwatch("teal", Color(0xFF1C93A8), Color(0xFFDCF0F3), Color(0xFF153337)),
    EntitySwatch("pink", Color(0xFFC2478A), Color(0xFFF8DFEE), Color(0xFF3A1E30)),
    EntitySwatch("orange", Color(0xFFD9711B), Color(0xFFFBE6D4), Color(0xFF3A2712)),
)

/**
 * The six a savings goal offers, in the reference's own order.
 *
 * A FILTER over [entitySwatches] rather than a list of its own: the moment it
 * became a second literal table, the two could drift and nobody would notice
 * until a goal and a category tagged "teal" rendered as different teals.
 */
val goalSwatchKeys: List<String> = listOf("green", "blue", "purple", "pink", "amber", "teal")

/** Looks a swatch up by the key the domain persisted, or `null` if it is unknown. */
fun entitySwatchFor(key: String): EntitySwatch? = entitySwatches.firstOrNull { it.key == key }

/**
 * What an entity wears when nobody has chosen for it, or when what they chose
 * is no longer in the palette.
 */
const val entitySwatchFallbackKey: String = "green"

/**
 * Resolves a persisted key to the swatch it names, falling back rather than
 * returning null — the mirror of `entityIconFor`.
 *
 * A screen that draws a row has no useful answer to "no colour": it still has
 * to paint a tile. Leaving it to the call site produced the same
 * `?: entitySwatchFor("green")!!` in two screens, where the literal key and the
 * forced unwrap were both invisible until one of them was wrong. This puts the
 * choice in one place and removes the `!!` entirely.
 */
fun entitySwatchOrFallback(key: String?): EntitySwatch =
    entitySwatches.firstOrNull { it.key == key }
        ?: entitySwatches.first { it.key == entitySwatchFallbackKey }

/**
 * The tint this swatch sits on in the theme currently in force.
 *
 * The branch belongs here rather than at each call site: a picker, a preview
 * row, a list row and a menu tile all need it, and four copies of
 * `if (dark) bgDark else bgLight` is four chances to get it backwards.
 */
@Composable
@ReadOnlyComposable
fun EntitySwatch.tint(): Color = if (BiyuyoTheme.isDark) bgDark else bgLight
