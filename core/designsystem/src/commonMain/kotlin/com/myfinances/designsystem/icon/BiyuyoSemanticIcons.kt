package com.myfinances.designsystem.icon

import androidx.compose.ui.graphics.vector.ImageVector
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowDown
import com.adamglin.phosphoricons.regular.ArrowUp
import com.adamglin.phosphoricons.regular.ArrowsLeftRight
import com.adamglin.phosphoricons.regular.Sliders
import com.adamglin.phosphoricons.regular.Trash

/**
 * The icon half of the design's accessibility rule, quoted literally in the
 * frontend PRD: *"Nunca solo color — siempre + signo, icono y etiqueta."*
 *
 * This is the direct counterpart of
 * [com.myfinances.designsystem.color.BiyuyoSemanticColors] and lives beside it
 * for the same reason: which glyph means "income" is a design token, not a
 * per-screen choice. Two screens picking different arrows for the same role
 * would break the rule as surely as dropping the icon entirely.
 *
 * Theme-invariant by construction — an icon's MEANING does not change between
 * light and dark; only its tint does, and that is the caller's business (see
 * `BiyuyoIcon` in `core/ui`).
 *
 * The [PhosphorIcons.Regular] weight is used throughout. Phosphor also ships
 * thin/light/bold/fill/duotone, but mixing weights across one screen reads as
 * an inconsistency rather than a hierarchy; a heavier weight is a deliberate
 * per-surface decision, not a default.
 */
object BiyuyoSemanticIcons {
    /**
     * Money in points DOWN — into the account. Direction is the channel a
     * colorblind user reads first, so it is literal rather than decorative,
     * matching the arrows the reference screens render.
     */
    val income: ImageVector = PhosphorIcons.Regular.ArrowDown

    /** Money out points UP — away from the account. See [income]. */
    val expense: ImageVector = PhosphorIcons.Regular.ArrowUp

    /**
     * A transfer moves sideways: it is neither in nor out of net worth, and the
     * horizontal axis says so without needing the label.
     */
    val transfer: ImageVector = PhosphorIcons.Regular.ArrowsLeftRight

    /**
     * An adjustment is a manual correction, not a flow of money, so it
     * deliberately avoids arrows altogether.
     */
    val adjustment: ImageVector = PhosphorIcons.Regular.Sliders

    /** Destructive actions (delete/archive confirmations). */
    val destructive: ImageVector = PhosphorIcons.Regular.Trash

    /**
     * Every semantic icon, for exhaustiveness checks. Ordered to match
     * [com.myfinances.designsystem.color.BiyuyoSemanticColors]' own field order
     * so the two can be read side by side.
     */
    val all: List<ImageVector> = listOf(income, expense, transfer, adjustment, destructive)
}
