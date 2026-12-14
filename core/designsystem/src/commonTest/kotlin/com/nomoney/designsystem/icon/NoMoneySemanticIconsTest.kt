package com.nomoney.designsystem.icon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [NoMoneySemanticIcons] is the icon half of the design's "never color alone"
 * rule — the direct counterpart of
 * [com.nomoney.designsystem.color.NoMoneySemanticColors]. These assertions
 * pin the two properties that rule depends on: every semantic role resolves an
 * icon, and no two roles share one.
 */
class NoMoneySemanticIconsTest {
    @Test
    fun `every semantic role resolves an icon`() {
        val icons = NoMoneySemanticIcons.all

        assertEquals(5, icons.size, "one icon per semantic role, no role left unmapped")
    }

    @Test
    fun `no two semantic roles share an icon`() {
        // The whole point of the icon channel is to distinguish roles WITHOUT
        // relying on color. Two roles sharing a glyph silently collapses that
        // channel back onto color alone.
        val icons = NoMoneySemanticIcons.all
        val names = icons.map { it.name }

        assertEquals(names.size, names.toSet().size, "duplicate icon across roles: $names")
    }

    @Test
    fun `money in and money out point opposite ways`() {
        // Direction is the signal a colorblind user reads first, so it must be
        // literal: in goes down (into the account), out goes up (away from it).
        // This mirrors the arrows the reference screens render.
        assertEquals("ArrowDown", NoMoneySemanticIcons.income.name)
        assertEquals("ArrowUp", NoMoneySemanticIcons.expense.name)
    }

    @Test
    fun `every icon carries drawable geometry`() {
        // An ImageVector with no paths renders as an empty box — it would pass a
        // null check and still leave the row with color as its only signal.
        for (icon in NoMoneySemanticIcons.all) {
            assertTrue(icon.root.iterator().hasNext(), "${icon.name} has no vector paths")
        }
    }
}
