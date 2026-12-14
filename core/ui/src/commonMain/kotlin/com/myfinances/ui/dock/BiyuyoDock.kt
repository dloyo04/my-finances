package com.myfinances.ui.dock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.designsystem.surface.NothingSurfaceStyle
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import com.myfinances.ui.color.onColorFor
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.motion.pressGrowth
import org.jetbrains.compose.ui.tooling.preview.Preview

/**
 * One destination in [BiyuyoDock].
 */
@Immutable
data class DockItem(val label: String, val icon: ImageVector)

/**
 * Diameter of each floating circular destination button, calibrated from the
 * approved Nothing OS mockup (`.dock-tab`: 50px circle, no outer dock bar).
 */
private val dockCircleSize: Dp = 50.dp

/**
 * Nothing OS floating circular bottom navigation: five independent circular
 * icon targets (four destinations plus optional [center] action) with NO outer
 * dock bar. The active destination circle lights up in Nothing Signal Red
 * ([BiyuyoTheme.colors.primary]); inactive destinations sit on tonal
 * [BiyuyoTheme.colors.surface].
 */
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
    val centerAt = items.size / 2

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            if (center != null && index == centerAt) {
                center()
            }

            val selected = index == selectedIndex
            val containerColor by animateColorAsState(
                targetValue = if (selected) colors.primary else colors.surface,
                animationSpec = tween(motion.quick, easing = motion.enter),
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) onColorFor(colors.primary) else colors.onSurfaceVariant,
                animationSpec = tween(motion.quick, easing = motion.enter),
            )

            val interactionSource = remember(item.label) { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(dockCircleSize)
                    .pressGrowth(interactionSource)
                    .then(style.surfaceModifier(CircleShape, SurfaceRole.Card, tint = containerColor))
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onSelect(index) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                BiyuyoIcon(
                    icon = item.icon,
                    contentDescription = item.label,
                    tint = contentColor,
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

@Preview
@Composable
private fun BiyuyoDockNothingStyledPreview() {
    BiyuyoTheme(darkTheme = true, surfaceStyle = NothingSurfaceStyle) {
        BiyuyoDock(items = previewItems, selectedIndex = 0, onSelect = {})
    }
}
