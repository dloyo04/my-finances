package com.myfinances.designsystem.color

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EntitySwatchesTest {

    @Test
    fun `every goal swatch key names a real entity swatch`() {
        // The reason the goal list is keys and not its own table. If it were a
        // second literal table the two could drift and nobody would notice
        // until a goal and a category both tagged "teal" rendered as different
        // teals. A typo here fails immediately instead.
        val known = entitySwatches.map { it.key }.toSet()
        val unknown = goalSwatchKeys.filterNot { it in known }

        assertTrue(unknown.isEmpty(), "goal swatch keys name no such swatch: $unknown")
    }

    @Test
    fun `swatch keys are unique so a persisted key resolves to exactly one color`() {
        // The domain persists the key, not an index. Two entries sharing one
        // key would make the lookup order-dependent — which is precisely what
        // keying by name instead of position is meant to rule out.
        val keys = entitySwatches.map { it.key }

        assertEquals(keys.size, keys.toSet().size, "duplicate swatch keys in $keys")
    }

    @Test
    fun `an unknown key resolves to null rather than silently to the first swatch`() {
        // A backup restored from a newer version can carry a key this build
        // does not know. Falling back to the first entry would repaint the
        // user's entities green without telling them.
        assertNull(entitySwatchFor("chartreuse"))
        assertNotNull(entitySwatchFor("teal"))
    }

    @Test
    fun `the eight swatches keep the values transcribed from the reference`() {
        // Pinned because they are TRANSCRIBED, not derived: `CategoriaEdit`,
        // `FuenteIngresoEdit` and `MetaAhorroDetalle` all render this same
        // eight, and a later edit that "tidied" one hex would drift the app
        // away from the design with nothing to catch it.
        val expected = mapOf(
            "green" to Triple(Color(0xFF1F6F54), Color(0xFFDCF2E7), Color(0xFF163828)),
            "red" to Triple(Color(0xFFB3241A), Color(0xFFFBE4E1), Color(0xFF3A1F1C)),
            "amber" to Triple(Color(0xFFC79118), Color(0xFFF7EFD9), Color(0xFF332711)),
            "blue" to Triple(Color(0xFF2F6FE0), Color(0xFFE1EAFB), Color(0xFF1B2A45)),
            "purple" to Triple(Color(0xFF7D4FC9), Color(0xFFECE2F9), Color(0xFF2C2140)),
            "teal" to Triple(Color(0xFF1C93A8), Color(0xFFDCF0F3), Color(0xFF153337)),
            "pink" to Triple(Color(0xFFC2478A), Color(0xFFF8DFEE), Color(0xFF3A1E30)),
            "orange" to Triple(Color(0xFFD9711B), Color(0xFFFBE6D4), Color(0xFF3A2712)),
        )

        assertEquals(expected.keys, entitySwatches.map { it.key }.toSet())
        for (swatch in entitySwatches) {
            val (fg, bgLight, bgDark) = expected.getValue(swatch.key)
            assertEquals(fg, swatch.swatch, "${swatch.key} swatch drifted")
            assertEquals(bgLight, swatch.bgLight, "${swatch.key} light tint drifted")
            assertEquals(bgDark, swatch.bgDark, "${swatch.key} dark tint drifted")
        }
    }
}
