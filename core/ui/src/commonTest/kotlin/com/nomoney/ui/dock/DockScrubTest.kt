package com.nomoney.ui.dock

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DockScrubTest {
    private val routes = listOf(DockRouteCenter(0, 25f), DockRouteCenter(1, 75f), DockRouteCenter(2, 175f), DockRouteCenter(3, 225f))
    @Test fun `ordinary taps and minor jitter do not claim a drag`() {
        assertEquals(DockGestureDirection.Pending, dockGestureDirection(4f, 2f, 8f))
        assertEquals(DockGestureDirection.Pending, dockGestureDirection(-8f, 7f, 8f))
    }
    @Test fun `horizontal slop claims both directions but vertical slop cancels`() {
        assertEquals(DockGestureDirection.Horizontal, dockGestureDirection(9f, 2f, 8f))
        assertEquals(DockGestureDirection.Horizontal, dockGestureDirection(-9f, 2f, 8f))
        assertEquals(DockGestureDirection.Rejected, dockGestureDirection(2f, 9f, 8f))
        assertEquals(DockGestureDirection.Rejected, dockGestureDirection(12f, -12f, 8f))
    }
    @Test fun `crossing center never selects registration and nearest destination wins`() {
        assertEquals(1, nearestDockRoute(routes, 123f))
        assertEquals(2, nearestDockRoute(routes, 127f))
        assertEquals(0, nearestDockRoute(routes, -999f))
        assertEquals(3, nearestDockRoute(routes, 999f))
        assertEquals(25f, clampDockScrub(routes, -200f))
        assertEquals(225f, clampDockScrub(routes, 900f))
    }
    @Test fun `physical centers map to the same logical destinations in RTL`() {
        val rtl = routes.map { it.copy(x = 250f - it.x) }
        assertEquals(3, nearestDockRoute(rtl, 23f))
        assertEquals(0, nearestDockRoute(rtl, 220f))
        assertEquals(2, nearestDockRoute(rtl, 80f))
    }
    @Test fun `unmeasured or invalid geometry cannot navigate`() {
        assertNull(nearestDockRoute(emptyList(), 0f))
        assertNull(nearestDockRoute(routes, Float.NaN))
        assertNull(clampDockScrub(emptyList(), 0f))
    }
}
