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

    @Test
    fun `piggy bank resolves to a real glyph rather than the fallback`() {
        val fallback = entityIcons.first { it.key == entityIconFallbackKey }.icon

        assertTrue(entityIconFor("piggy-bank") !== fallback)
    }

    @Test
    fun `the category picker offers exactly eighteen icons`() {
        assertEquals(18, categoryPickerIcons.size)
    }

    @Test
    fun `the income source picker offers exactly sixteen icons`() {
        assertEquals(16, incomeSourcePickerIcons.size)
    }

    /**
     * The direct falsifier of two independent catalogs (one per feature): a key
     * that lives only in the source picker's subset must still resolve through
     * the single shared resolver, because a category could persist any key at
     * all if it were ever reparented into existence from seed data.
     */
    @Test
    fun `a key present only in the income source subset still resolves via the shared resolver`() {
        val incomeOnlyKey = incomeSourcePickerIcons
            .map { it.key }
            .first { key -> categoryPickerIcons.none { it.key == key } }
        val fallback = entityIcons.first { it.key == entityIconFallbackKey }.icon

        assertTrue(entityIconFor(incomeOnlyKey) !== fallback)
    }
}
