package com.myfinances.categorization.domain

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CategoryTest {

    private fun stubCategory(name: String = "Groceries") = Category(
        id = "cat-1",
        name = name,
        kind = CategoryKind.EXPENSE,
    )

    @Test
    fun `category name must not be blank`() {
        assertFailsWith<IllegalArgumentException> {
            stubCategory(name = "   ")
        }
    }

    @Test
    fun `root category has a null parentId by default`() {
        assertNull(stubCategory().parentId)
    }
}
