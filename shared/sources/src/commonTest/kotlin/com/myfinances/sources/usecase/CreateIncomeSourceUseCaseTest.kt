package com.myfinances.sources.usecase

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CreateIncomeSourceUseCaseTest {

    @Test
    fun `creating an income source persists it`() = runTest {
        val repository = FakeIncomeSourceRepository()
        val useCase = CreateIncomeSourceUseCase(repository)

        val result = useCase(id = "src-1", name = "Freelance Client A")

        assertIs<CreateIncomeSourceUseCase.Result.Created>(result)
        assertEquals("Freelance Client A", repository.getAll().first().single().name)
    }

    @Test
    fun `creating with isSeparateContext true persists the flag`() = runTest {
        val repository = FakeIncomeSourceRepository()
        val useCase = CreateIncomeSourceUseCase(repository)

        useCase(id = "src-1", name = "Side Business", isSeparateContext = true)

        assertTrue(repository.getById("src-1")!!.isSeparateContext)
    }

    @Test
    fun `creating a blank name returns BlankName without throwing`() = runTest {
        val repository = FakeIncomeSourceRepository()
        val useCase = CreateIncomeSourceUseCase(repository)

        val result = useCase(id = "src-1", name = "   ")

        assertEquals(CreateIncomeSourceUseCase.Result.BlankName, result)
        assertTrue(repository.getAll().first().isEmpty())
    }
}
