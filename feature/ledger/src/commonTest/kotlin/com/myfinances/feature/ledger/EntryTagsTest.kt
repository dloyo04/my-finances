package com.myfinances.feature.ledger

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EntryTagsTest {

    @Test
    fun `a tag is trimmed stripped of its hash and lowercased`() {
        assertEquals("mercado", EntryTags.normalize(" #Mercado "))
    }

    @Test
    fun `a plain word is only lowercased`() {
        assertEquals("cafe", EntryTags.normalize("CAFE"))
    }

    @Test
    fun `every leading hash is stripped`() {
        assertEquals("esencial", EntryTags.normalize("##Esencial"))
    }

    @Test
    fun `a hash inside the word is kept`() {
        assertEquals("a#b", EntryTags.normalize("#a#b"))
    }

    @Test
    fun `a lone hash is refused`() {
        assertNull(EntryTags.normalize("#"))
    }

    @Test
    fun `blank text is refused`() {
        assertNull(EntryTags.normalize("   "))
        assertNull(EntryTags.normalize(""))
    }

    @Test
    fun `whitespace between the hash and the word is trimmed after stripping`() {
        assertEquals("mercado", EntryTags.normalize("# mercado"))
    }

    @Test
    fun `adding a tag appends its normalised form`() {
        assertEquals(listOf("esencial", "mercado"), EntryTags.add(listOf("esencial"), " #Mercado "))
    }

    @Test
    fun `adding a duplicate after normalisation leaves the list unchanged`() {
        assertEquals(listOf("mercado"), EntryTags.add(listOf("mercado"), "#MERCADO"))
    }

    @Test
    fun `adding a refused tag leaves the list unchanged`() {
        assertEquals(listOf("mercado"), EntryTags.add(listOf("mercado"), "#"))
    }

    @Test
    fun `removing a tag drops only that tag`() {
        assertEquals(listOf("esencial"), EntryTags.remove(listOf("esencial", "mercado"), "mercado"))
    }
}
