package com.myfinances.ui.dock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.ui.icon.BiyuyoIcon
import org.jetbrains.compose.ui.tooling.preview.Preview

// See the equivalent note in `com.myfinances.ui.button.BiyuyoButton`: this
// file stays on the JetBrains `Preview` alias rather than the deprecated
// warning's androidx-namespaced suggestion, which does not yet resolve on
// this project's iOS klib targets.

/**
 * One destination in the [BiyuyoDock].
 *
 * [icon] is an [ImageVector] rather than a composable slot — unlike
 * [com.myfinances.ui.entry.EntryRow], whose icon is a slot the caller paints.
 * A dock paints every destination identically and tints by selection, so a slot
 * would hand callers a decision the dock has to override anyway. WHICH vector
 * still belongs to the caller: pull it from
 * [com.myfinances.designsystem.icon.BiyuyoSemanticIcons] or name a Phosphor
 * weight directly.
 */
@Immutable
data class DockItem(val label: String, val icon: ImageVector)

/**
 * The shell's persistent navigation surface: a horizontal row of destinations
 * over a single glass sheet.
 *
 * Dumb, like everything else in this package. It renders [items] and reports
 * taps as an index into that list — it resolves no routes, holds no state, and
 * knows nothing about a navigation library. The composition root owns that.
 *
 * [onSelect] fires even when the tapped destination is ALREADY selected. A shell
 * commonly wants that event to pop the tab's back stack to its root, and it
 * cannot if the dock quietly swallows it as a no-op.
 *
 * A [selectedIndex] outside [items]' bounds renders every destination
 * unselected instead of throwing. The dock is often the only way back to the
 * rest of the app, so a stale restored index must not be able to take it down.
 *
 * [style] follows the ambient [com.myfinances.designsystem.LocalSurfaceStyle]
 * and composites through [SurfaceRole.Dock], which carries the tier's dock
 * shadow. Note the glass guide's "one primary glass sheet per view" rule: on a
 * screen that already floats a modal or a stack of glass cards, this sheet is
 * usually the one to keep, and the others should step down.
 *
 * [center] is an optional slot for a hero action (the shell's FAB) rendered
 * at `items.size / 2`, between the destinations that land on either side of
 * it. It is deliberately NOT a [DockItem]: it never enters [items], never
 * consumes an index, and never participates in [selectedIndex] — every
 * existing destination keeps the exact index it always reported, by
 * construction. The dock does not tint, size, or wrap it in a click target
 * either — same "caller paints, dock lays out" split [DockItem.icon]
 * documents; the shell owns the FAB's own tap handling and press motion.
 */
/**
 * The current slot's label, one step heavier than the rest.
 *
 * Weight carries the selection ALONGSIDE the tint, deliberately: colour alone
 * is the one channel a portion of users cannot read, and a tab bar that says
 * where you are in hue only says it to everyone else. No token carries this —
 * `typography.caption` fixes a size the dock keeps and a weight it overrides on
 * exactly one item at a time, which is a per-state calibration rather than a
 * second text style.
 */
private val selectedLabelWeight: FontWeight = FontWeight.Bold

/** The resting weight, one step lighter than `typography.caption`'s own Medium. */
private val unselectedLabelWeight: FontWeight = FontWeight.Normal

@Composable
fun BiyuyoDock(
    items: List<DockItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
    center: (@Composable () -> Unit)? = null,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val motion = BiyuyoTheme.motion
    val typography = BiyuyoTheme.typography
    val centerAt = items.size / 2

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(BiyuyoTheme.shapes.dock, SurfaceRole.Dock))
            .padding(vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            if (center != null && index == centerAt) {
                center()
            }

            val selected = index == selectedIndex
            // The brand hue marks the selected destination; the rest stay
            // neutral. Same 60-30-10 reasoning as the button variants: if every
            // destination were tinted, none would read as current.
            //
            // Faded rather than switched: moving between tabs is a
            // user-triggered state change, and a highlight that jumps between
            // two slots reads as a repaint rather than as travel.
            val contentColor by animateColorAsState(
                targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
                animationSpec = tween(motion.quick, easing = motion.enter),
            )

            val interactionSource = remember(item.label) { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    // `selectable`, not `clickable`: the tint and the weight say
                    // which destination is current to anyone who can SEE the
                    // dock, and said it to nothing else. A tab bar that cannot
                    // report where you are is a tab bar you cannot navigate
                    // without looking.
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onSelect(index) },
                    )
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                // Described, not `null`: a dock item is a control whose glyph is
                // its primary identity. The label below is a visual aid that a
                // screen reader should not have to depend on.
                BiyuyoIcon(icon = item.icon, contentDescription = item.label, tint = contentColor)
                BasicText(
                    text = item.label,
                    // `caption`, not `label`: the word under the glyph annotates
                    // an icon that already carries the destination's identity.
                    style = typography.caption.copy(
                        color = contentColor,
                        fontWeight = if (selected) selectedLabelWeight else unselectedLabelWeight,
                    ),
                )
            }
        }
    }
}

private val previewItems = listOf(
    DockItem(label = "Inicio", icon = BiyuyoSemanticIcons.income),
    DockItem(label = "Movimientos", icon = BiyuyoSemanticIcons.expense),
    DockItem(label = "Ajustes", icon = BiyuyoSemanticIcons.adjustment),
)

@Preview
@Composable
private fun BiyuyoDockLightPreview() {
    BiyuyoTheme(darkTheme = false) {
        BiyuyoDock(items = previewItems, selectedIndex = 0, onSelect = {})
    }
}

@Preview
@Composable
private fun BiyuyoDockDarkPreview() {
    BiyuyoTheme(darkTheme = true) {
        BiyuyoDock(items = previewItems, selectedIndex = 1, onSelect = {})
    }
}

/** Proves `style` still overrides the ambient tier, as in `AccountCardSolidStyledPreview`. */
@Preview
@Composable
private fun BiyuyoDockSolidStyledPreview() {
    BiyuyoTheme(darkTheme = false) {
        BiyuyoDock(
            items = previewItems,
            selectedIndex = 0,
            onSelect = {},
            style = SolidSurfaceStyle,
        )
    }
}
