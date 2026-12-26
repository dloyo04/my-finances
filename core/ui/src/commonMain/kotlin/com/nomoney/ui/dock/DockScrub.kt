package com.nomoney.ui.dock

import kotlin.math.abs
import kotlin.math.max

internal data class DockRouteCenter(val index: Int, val x: Float)
internal enum class DockGestureDirection { Pending, Horizontal, Rejected }

/** Lock a direction only once real touch slop has been crossed. Vertical movement never navigates. */
internal fun dockGestureDirection(dx: Float, dy: Float, touchSlop: Float): DockGestureDirection =
    if (max(abs(dx), abs(dy)) <= touchSlop) DockGestureDirection.Pending
    else if (abs(dx) > abs(dy)) DockGestureDirection.Horizontal
    else DockGestureDirection.Rejected

internal fun clampDockScrub(centers: List<DockRouteCenter>, x: Float): Float? {
    if (!x.isFinite() || centers.isEmpty()) return null
    return x.coerceIn(centers.minOf { it.x }, centers.maxOf { it.x })
}

/** Only measured destination centers are candidates; there is deliberately no center-action index. */
internal fun nearestDockRoute(centers: List<DockRouteCenter>, x: Float): Int? =
    if (!x.isFinite()) null else centers.minWithOrNull(compareBy<DockRouteCenter> { abs(it.x - x) }.thenBy { it.index })?.index
