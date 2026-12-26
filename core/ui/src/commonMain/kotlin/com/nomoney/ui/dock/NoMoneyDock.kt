package com.nomoney.ui.dock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.minimumTouchTargetSize
import com.nomoney.designsystem.icon.NoMoneySemanticIcons
import com.nomoney.designsystem.surface.NothingSurfaceStyle
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.designsystem.surface.SurfaceStyle
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.motion.pressGrowth
import org.jetbrains.compose.ui.tooling.preview.Preview

@Immutable
data class DockItem(val label: String, val icon: ImageVector)

/** Central disk and discrete dot calibrations from the approved instrument-panel preview. */
private val matrixDiskSize = 52.dp
private val railDotRadius = 0.7.dp
private val activeDotRadius = 1.8.dp
private val diskDotRadius = 0.75.dp
private val plusDotRadius = 1.55.dp
/** Keep the underlying dot matrix visible without fading the navigation icons. */
private const val dockSurfaceOpacity = 0.48f

/** Bottom navigation exposes only destinations as tabs. The center action is its own control. */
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
    val shape = NoMoneyTheme.shapes.pill
    val centerAt = items.size / 2
    val absoluteCenters = remember(items) { mutableStateMapOf<Int, Float>() }
    var originX by remember { mutableFloatStateOf(0f) }
    val routeCenters = items.indices.mapNotNull { index ->
        absoluteCenters[index]?.let { DockRouteCenter(index, it - originX) }
    }
    val latestCenters by rememberUpdatedState(routeCenters)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val selectedCenter = routeCenters.firstOrNull { it.index == selectedIndex }?.x
    var scrubX by remember { mutableStateOf<Float?>(null) }
    var settleFrom by remember { mutableStateOf<Float?>(null) }
    val animation = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(selectedCenter, scrubX) {
        if (scrubX == null) {
            if (selectedCenter == null) {
                initialized = false
                settleFrom = null
            } else {
                val from = settleFrom
                if (from != null) {
                    animation.snapTo(from)
                    initialized = true
                    settleFrom = null
                } else if (!initialized) {
                    animation.snapTo(selectedCenter)
                    initialized = true
                }
                animation.animateTo(selectedCenter, tween(motion.standard, easing = motion.enter))
            }
        }
    }
    val surface = colors.surface.copy(alpha = dockSurfaceOpacity)
    BoxWithConstraints(modifier) {
        val slots = items.size + if (center != null) 1 else 0
        val wide = maxWidth >= minimumTouchTargetSize * items.size +
            (if (center != null) matrixDiskSize else 0.dp) + spacing.md * (slots + 1)
        val gap = if (wide) spacing.md else spacing.xs
        val horizontalInset = if (wide) spacing.md else spacing.sm
        Box(
            Modifier
                .onGloballyPositioned { originX = it.positionInRoot().x }
                .clip(shape)
                .then(style.surfaceModifier(shape, SurfaceRole.Dock, tint = surface))
                .drawWithContent {
                    val pitch = spacing.xs.toPx()
                    val inset = spacing.lg.toPx()
                    val railY = pitch - railDotRadius.toPx()
                    val innerY = railY + pitch
                    if (size.height > innerY * 2f && size.width > inset * 2f) {
                        val count = ((size.width - inset * 2f) / pitch).toInt()
                        val start = (size.width - count * pitch) / 2f
                        for (i in 0..count) {
                            val x = start + i * pitch
                            drawCircle(colors.outlineStrong, railDotRadius.toPx(), Offset(x, railY))
                            drawCircle(colors.outlineStrong, railDotRadius.toPx(), Offset(x, size.height - railY))
                            drawCircle(colors.outlineStrong, railDotRadius.toPx(), Offset(x, innerY))
                            drawCircle(colors.outlineStrong, railDotRadius.toPx(), Offset(x, size.height - innerY))
                        }
                    }
                    drawContent()
                    val x = scrubX ?: settleFrom ?: selectedCenter?.let {
                        if (initialized) animation.value else it
                    }
                    if (x != null && x.isFinite() && size.height > innerY * 2f) {
                        drawCircle(colors.primary, activeDotRadius.toPx(), Offset(x, railY))
                        drawCircle(colors.primary, activeDotRadius.toPx(), Offset(x, size.height - railY))
                        drawCircle(colors.primary, activeDotRadius.toPx(), Offset(x, innerY))
                        drawCircle(colors.primary, activeDotRadius.toPx(), Offset(x, size.height - innerY))
                    }
                }
                .pointerInput(items.size, center != null, selectedIndex) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var direction = DockGestureDirection.Pending
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.isConsumed) break
                                if (event.changes.any { it.id != down.id && it.pressed }) {
                                    event.changes.forEach { it.consume() }
                                    break
                                }
                                if (direction == DockGestureDirection.Pending) {
                                    val delta = change.position - down.position
                                    direction = dockGestureDirection(delta.x, delta.y, viewConfiguration.touchSlop)
                                }
                                if (!change.pressed) {
                                    if (direction != DockGestureDirection.Pending) change.consume()
                                    if (direction == DockGestureDirection.Horizontal) {
                                        val end = clampDockScrub(latestCenters, change.position.x)
                                        val target = end?.let { nearestDockRoute(latestCenters, it) }
                                        settleFrom = scrubX ?: end
                                        scrubX = null
                                        if (target != null) latestOnSelect(target)
                                    }
                                    break
                                }
                                if (direction != DockGestureDirection.Pending) {
                                    change.consume()
                                    if (direction == DockGestureDirection.Horizontal) {
                                        scrubX = clampDockScrub(latestCenters, change.position.x)
                                    }
                                } else {
                                    val final = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id } ?: break
                                    if (final.isConsumed && final.position != final.previousPosition) break
                                }
                            }
                        } finally {
                            if (scrubX != null) {
                                settleFrom = scrubX
                                scrubX = null
                            }
                        }
                    }
                },
        ) {
            Row(
                Modifier.padding(horizontal = horizontalInset, vertical = spacing.xs).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    if (center != null && index == centerAt) center()
                    val selected = index == selectedIndex
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
                        animationSpec = tween(motion.standard, easing = motion.enter),
                        label = "dockIconColor",
                    )
                    val interactionSource = remember(item.label) { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(minimumTouchTargetSize)
                            .onGloballyPositioned { absoluteCenters[index] = it.positionInRoot().x + it.size.width / 2f }
                            .selectable(selected = selected, role = Role.Tab, interactionSource = interactionSource,
                                indication = null, onClick = { onSelect(index) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(icon = item.icon, contentDescription = item.label, tint = contentColor)
                    }
                }
            }
        }
    }
}

/** The shell's center remains a normal accessible button, not a scrub route. */
@Composable
fun DockMatrixAction(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val disk = colors.surfaceVariant
    Canvas(
        modifier = modifier.size(matrixDiskSize)
            .semantics { this.contentDescription = contentDescription }
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .pressGrowth(interactionSource, growth = spacing.xs)
            .clip(NoMoneyTheme.shapes.pill)
            .background(disk),
    ) {
        val middle = center
        val step = spacing.xs.toPx()
        val limit = (size.minDimension / 2f - step).coerceAtLeast(0f)
        val cells = (limit / step).toInt()
        for (i in -cells..cells) for (j in -cells..cells) {
            val offset = Offset(i * step, j * step)
            if (offset.getDistance() <= limit) drawCircle(colors.outlineStrong, diskDotRadius.toPx(), middle + offset)
        }
        val plusInk = onColorFor(disk)
        for (i in -4..4) {
            drawCircle(plusInk, plusDotRadius.toPx(), middle + Offset(i * step, 0f))
            if (i != 0) drawCircle(plusInk, plusDotRadius.toPx(), middle + Offset(0f, i * step))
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
