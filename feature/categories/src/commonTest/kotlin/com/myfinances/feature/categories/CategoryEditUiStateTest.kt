package com.myfinances.feature.categories

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CategoryEditUiStateTest {

    /**
     * The falsifiable shape from the spec: whitespace alone must never enable
     * save, and one real character always must. Neither half alone catches an
     * implementation using `name.isNotEmpty()` without `.trim()`.
     */
    @Test
    fun `save stays disabled while the name is blank or whitespace only`() {
        assertFalse(CategoryEditUiState(name = "").canSave)
        assertFalse(CategoryEditUiState(name = "   ").canSave)
    }

    @Test
    fun `save becomes enabled once the name carries one real character`() {
        assertTrue(CategoryEditUiState(name = "M").canSave)
        assertTrue(CategoryEditUiState(name = "  Mascotas  ").canSave)
    }
}
