package com.myfinances.feature.ledger

import com.myfinances.designsystem.color.darkCategoryPalette
import com.myfinances.designsystem.color.lightCategoryPalette
import com.myfinances.reporting.domain.DashboardHomeService
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A regression guard, not a behavior test: `DashboardScreen` indexes
 * `BiyuyoTheme.categoryPalette` directly by every named [CategoryShare][com.myfinances.reporting.domain.CategoryShare]'s
 * position (design D-C), which is only safe while the palette is at least as
 * long as [DashboardHomeService.MAX_NAMED_CATEGORIES]. `:feature:ledger` is the
 * one module that can see both `:core:designsystem`'s palette and
 * `:shared:reporting`'s cap, so it is the only place this can be pinned.
 *
 * Both palettes already satisfy this today (`CategoryPaletteTest` in
 * `:core:designsystem` pins their exact 5-color content) — this test would
 * only ever go RED if a future change shrank a palette below the cap without
 * updating both together, which is precisely the defect it exists to catch.
 */
class CategoryPaletteGuardTest {

    @Test
    fun `light category palette has at least MAX_NAMED_CATEGORIES colors`() {
        assertTrue(lightCategoryPalette.size >= DashboardHomeService.MAX_NAMED_CATEGORIES)
    }

    @Test
    fun `dark category palette has at least MAX_NAMED_CATEGORIES colors`() {
        assertTrue(darkCategoryPalette.size >= DashboardHomeService.MAX_NAMED_CATEGORIES)
    }
}
