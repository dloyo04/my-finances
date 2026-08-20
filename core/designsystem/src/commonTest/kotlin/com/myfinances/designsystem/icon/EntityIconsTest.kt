package com.myfinances.designsystem.icon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class EntityIconsTest {

    @Test
    fun `no two keys name the same glyph`() {
        val distinctGlyphs = entityIcons.map { it.icon }.distinct()

        assertEquals(entityIcons.size, distinctGlyphs.size)
    }

    @Test
    fun `no key appears twice`() {
        val distinctKeys = entityIcons.map { it.key }.distinct()

        assertEquals(entityIcons.size, distinctKeys.size)
    }

    /**
     * Asserted on the resolved glyph rather than on the key's presence: a
     * fallback key that names nothing in the catalog would still be "present"
     * as a constant and would still resolve to nothing.
     */
    @Test
    fun `an unknown key resolves to the fallback glyph`() {
        val fallback = entityIcons.first { it.key == entityIconFallbackKey }.icon

        assertSame(fallback, entityIconFor("no-such-icon"))
        assertSame(fallback, entityIconFor(null))
    }

    @Test
    fun `a known key resolves to its own glyph`() {
        entityIcons.forEach { entry ->
            assertSame(entry.icon, entityIconFor(entry.key), entry.key)
        }
    }

    /**
     * Keys are persisted, so their spelling is a data contract rather than a
     * label. A key rewritten in another convention orphans every entity already
     * carrying the old one — the same reason category ids stay stable while
     * their names are free to change.
     */
    @Test
    fun `every key is lowercase kebab case`() {
        val kebabCase = Regex("[a-z]+(-[a-z]+)*")

        entityIcons.forEach { entry ->
            assertTrue(kebabCase.matches(entry.key), entry.key)
        }
    }
}
