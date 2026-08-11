package com.myfinances.feature.ledger

import com.myfinances.designsystem.color.lightBiyuyoSemanticColors
import com.myfinances.ledger.domain.EntryType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * [categoryVisuals] is pure, so the allowlist/fallback mapping is testable without a Compose
 * host — same shape [EntryVisuals]'s own [entryVisuals] establishes.
 */
class CategoryVisualsTest {

    private val semanticColors = lightBiyuyoSemanticColors
    private val expenseFallback = entryVisuals(EntryType.EXPENSE, semanticColors)

    @Test
    fun `a null icon falls back to the entry's own visuals`() {
        val visuals = categoryVisuals(icon = null, fallback = expenseFallback, semanticColors = semanticColors)

        assertEquals(expenseFallback.icon, visuals.icon)
        assertEquals(expenseFallback.tint, visuals.tint)
    }

    @Test
    fun `an unrecognized icon name falls back to the entry's own visuals`() {
        val visuals = categoryVisuals(icon = "not-a-real-icon", fallback = expenseFallback, semanticColors = semanticColors)

        assertEquals(expenseFallback.icon, visuals.icon)
        assertEquals(expenseFallback.tint, visuals.tint)
    }

    @Test
    fun `a recognized icon name resolves a distinct glyph and the neutral adjustment tint`() {
        val visuals = categoryVisuals(icon = "cart", fallback = expenseFallback, semanticColors = semanticColors)

        assertNotEquals(expenseFallback.icon, visuals.icon)
        assertEquals(semanticColors.adjustment.fg, visuals.tint)
    }
}
