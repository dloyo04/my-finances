package com.myfinances.feature.ledger

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Briefcase
import com.adamglin.phosphoricons.regular.Car
import com.adamglin.phosphoricons.regular.ForkKnife
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.ShoppingCart
import com.myfinances.designsystem.color.BiyuyoSemanticColors

/**
 * A category row's icon/tint pair — sibling of [EntryVisuals]/[entryVisuals], same pure/internal/
 * testable shape (design "Interfaces" section).
 */
internal data class CategoryVisuals(val icon: ImageVector, val tint: Color)

/**
 * A small, deliberately incomplete allowlist mapping [com.myfinances.categorization.domain.Category.icon]'s
 * stored string to a Phosphor glyph (design D5) — never a raw hex parse of `Category.color`. Every
 * category the app creates today leaves `icon` null (D5's verified finding: nothing in production
 * writes it), so this list exists for forward compatibility rather than any icon actually reaching
 * it today; [categoryVisuals] falls back to [EntryVisuals] for every name not on it.
 */
private val categoryIconAllowlist: Map<String, ImageVector> = mapOf(
    "cart" to PhosphorIcons.Regular.ShoppingCart,
    "food" to PhosphorIcons.Regular.ForkKnife,
    "home" to PhosphorIcons.Regular.House,
    "car" to PhosphorIcons.Regular.Car,
    "briefcase" to PhosphorIcons.Regular.Briefcase,
)

/**
 * Resolves one category row's icon/tint pair. [icon] is [com.myfinances.categorization.domain.Category.icon]'s
 * stored string — `null` or an unrecognized name both fall back to [fallback] (the entry's own
 * [entryVisuals] pair), so a category row never renders without an icon.
 *
 * A resolved allowlist glyph is a literal category illustration (a cart, a house), not the entry's
 * directional in/out arrow — pairing it with [fallback]'s own semantic tint would misread as "this
 * category IS an income/expense arrow". It takes the neutral [BiyuyoSemanticColors.adjustment] tint
 * instead, the same "manual correction, not a flow" pairing [entryVisuals] already gives
 * [com.myfinances.ledger.domain.EntryType.ADJUSTMENT]. The fallback case keeps [fallback]'s tint
 * because there the icon IS that directional arrow, and arrow + its own color is one coherent glyph.
 */
internal fun categoryVisuals(
    icon: String?,
    fallback: EntryVisuals,
    semanticColors: BiyuyoSemanticColors,
): CategoryVisuals {
    val allowlisted = icon?.let { categoryIconAllowlist[it] }
    return if (allowlisted != null) {
        CategoryVisuals(icon = allowlisted, tint = semanticColors.adjustment.fg)
    } else {
        CategoryVisuals(icon = fallback.icon, tint = fallback.tint)
    }
}
