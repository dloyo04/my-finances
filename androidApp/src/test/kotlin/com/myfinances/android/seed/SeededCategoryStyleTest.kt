package com.myfinances.android.seed

import com.myfinances.categorization.domain.DefaultCategoryTree
import com.myfinances.designsystem.color.entitySwatchFor
import com.myfinances.designsystem.icon.entityIcons
import org.junit.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The seeded tree names an icon and a colour by key; the design system decides
 * what those keys draw. Neither module can see the other — that is the layering
 * working as intended — so the composition root is the only place the two
 * halves are visible at once, and therefore the only place a mismatch can be
 * caught before a user sees it.
 *
 * A typo here is silent by construction: an unknown icon key resolves to the
 * fallback glyph and an unknown colour is simply skipped, so the row renders,
 * looks plausible, and is wrong.
 */
class SeededCategoryStyleTest {

    /**
     * Asserted against the CATALOG, not against `entityIconFor`. The resolver
     * falls back rather than failing, so a test that called it would pass for
     * every string ever written — including the misspelled ones this exists to
     * catch.
     */
    @Test
    fun `every icon the seeded tree names is one the design system can draw`() {
        val knownKeys = entityIcons.map { it.key }.toSet()

        DefaultCategoryTree.categories().forEach { category ->
            assertTrue(category.icon in knownKeys, "${category.id} wears ${category.icon}")
        }
    }

    @Test
    fun `every colour the seeded tree names is one the design system can tint`() {
        DefaultCategoryTree.categories().forEach { category ->
            assertNotNull(entitySwatchFor(category.color.orEmpty()), "${category.id} wears ${category.color}")
        }
    }
}
