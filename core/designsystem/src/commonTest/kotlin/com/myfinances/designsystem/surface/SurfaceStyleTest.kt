package com.myfinances.designsystem.surface

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * `SurfaceStyle` itself is a single-abstract-member compiler contract with
 * no `kotlin.test` reach — only `SurfaceRole`, the pure enum it parameterizes
 * on, is asserted here.
 */
class SurfaceStyleTest {
    @Test
    fun `SurfaceRole has exactly four entries in this order`() {
        // Selection joined the original three when selectable controls (chips,
        // segmented thumbs) needed a surface that washes harder than a passive
        // container. Appended last on purpose: the enum's order is asserted, so
        // inserting mid-list would be a silent behavior change for anything
        // that iterates it.
        assertEquals(
            listOf(SurfaceRole.Card, SurfaceRole.Dock, SurfaceRole.Modal, SurfaceRole.Selection),
            SurfaceRole.entries,
        )
    }
}
