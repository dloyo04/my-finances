package com.myfinances.sources.domain

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class IncomeSourceTest {

    private fun stubSource(name: String = "Freelance Client A") = IncomeSource(
        id = "src-1",
        name = name,
    )

    @Test
    fun `income source name must not be blank`() {
        assertFailsWith<IllegalArgumentException> {
            stubSource(name = "   ")
        }
    }

    @Test
    fun `income source defaults to shared common pool context`() {
        assertFalse(stubSource().isSeparateContext)
    }
}
