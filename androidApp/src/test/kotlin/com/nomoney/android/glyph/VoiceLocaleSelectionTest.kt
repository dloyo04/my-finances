package com.nomoney.android.glyph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class VoiceLocaleSelectionTest {
    @Test
    fun `Spanish device locale uses Spain when support cannot be queried`() {
        assertEquals("es-ES", fallbackVoiceLocale(Locale.forLanguageTag("es-VE")))
        assertEquals("es-ES", fallbackVoiceLocale(Locale.forLanguageTag("es-MX")))
    }

    @Test
    fun `non Spanish device locale keeps recognizer default when support cannot be queried`() {
        assertNull(fallbackVoiceLocale(Locale.US))
    }

    @Test
    fun `installed Spanish is preferred over online languages`() {
        assertEquals("es-MX", selectSpanishVoiceLocale(listOf("en-US", "es-MX"), listOf("es-ES")))
    }

    @Test
    fun `supported online Spanish is used when none is installed`() {
        assertEquals("es-ES", selectSpanishVoiceLocale(listOf("en-US"), listOf("es-ES")))
    }

    @Test
    fun `no Spanish leaves the recognizer default unchanged`() {
        assertNull(selectSpanishVoiceLocale(listOf("en-US"), listOf("fr-FR")))
    }
}
