package com.nomoney.ui.dock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.background.nothingDotMatrixBackground
import com.nomoney.designsystem.icon.NoMoneySemanticIcons
import com.nomoney.designsystem.surface.NothingSurfaceStyle
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.designsystem.surface.SurfaceStyle
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.motion.pressGrowth
import org.jetbrains.compose.ui.tooling.preview.Preview

/**
 * One destination in [NoMoneyDock].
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
 * ([NoMoneyTheme.colors.primary]); inactive destinations sit on tonal
 * [NoMoneyTheme.colors.surface].
 */
@Composable
fun NoMoneyDock(
    items: List<DockItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    modifier: Modifier = Modifier,
    center: (@Composable () -> Unit)? = null,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val motion = NoMoneyTheme.motion
    val centerAt = items.size / 2

    // Compact, high-contrast floating capsule that groups the 5 dock targets
    // closely together and separates them cleanly from cards/text scrolling underneath.
    // The active tab uses crisp monochrome inversion (onSurface/background) so ONLY
    // the center transaction `+` FAB carries Signal Red.
    Row(
        modifier = modifier
            .clip(CircleShape)
            .nothingDotMatrixBackground(NoMoneyTheme.isDark)
            .background(colors.surface.copy(alpha = 0.70f), CircleShape)
            .padding(horizontal = spacing.md, vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            if (center != null && index == centerAt) {
                center()
            }

            val selected = index == selectedIndex
            val contentColor by animateColorAsState(
                targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
                animationSpec = tween(motion.quick, easing = motion.enter),
            )

            val interactionSource = remember(item.label) { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .size(dockCircleSize)
                    .pressGrowth(interactionSource)
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onSelect(index) },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            ) {
                NoMoneyIcon(
                    icon = item.icon,
                    contentDescription = item.label,
                    tint = contentColor,
                )
                if (selected) {
                    Box(modifier = Modifier.size(4.dp).background(colors.primary, CircleShape))
                } else {
                    Spacer(modifier = Modifier.size(4.dp))
                }
            }
        }
    }
}

private val previewItems = listOf(
    DockItem(label = "Inicio", icon = NoMoneySemanticIcons.income),
    DockItem(label = "Movimientos", icon = NoMoneySemanticIcons.expense),
    DockItem(label = "Ajustes", icon = NoMoneySemanticIcons.adjustment),
)

@Preview
@Composable
private fun NoMoneyDockLightPreview() {
    NoMoneyTheme(darkTheme = false) {
        NoMoneyDock(items = previewItems, selectedIndex = 0, onSelect = {})
    }
}

@Preview
@Composable
private fun NoMoneyDockDarkPreview() {
    NoMoneyTheme(darkTheme = true) {
        NoMoneyDock(items = previewItems, selectedIndex = 1, onSelect = {})
    }
}

@Preview
@Composable
private fun NoMoneyDockNothingStyledPreview() {
    NoMoneyTheme(darkTheme = true, surfaceStyle = NothingSurfaceStyle) {
        NoMoneyDock(items = previewItems, selectedIndex = 0, onSelect = {})
    }
}
