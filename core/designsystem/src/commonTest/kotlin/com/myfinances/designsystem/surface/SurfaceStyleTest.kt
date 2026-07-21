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
    fun `SurfaceRole has exactly three entries in this order`() {
        assertEquals(listOf(SurfaceRole.Card, SurfaceRole.Dock, SurfaceRole.Modal), SurfaceRole.entries)
    }
}
