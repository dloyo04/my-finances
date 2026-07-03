package com.myfinances.exchange.usecase

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CreateExchangeRateSourceUseCaseTest {

    @Test
    fun `creating a source with a valid name persists and returns it`() = runTest {
        val repository = FakeExchangeRateSourceRepository()
        val useCase = CreateExchangeRateSourceUseCase(repository)

        val result = useCase(id = "s1", name = "BCV", note = "Official")

        val created = assertIs<CreateExchangeRateSourceUseCase.Result.Created>(result)
        assertEquals("BCV", created.source.name)
        assertEquals("Official", created.source.note)
        assertEquals(1, repository.getAll().first().size)
    }

    @Test
    fun `creating a source with a blank name returns BlankName and does not persist`() = runTest {
        val repository = FakeExchangeRateSourceRepository()
        val useCase = CreateExchangeRateSourceUseCase(repository)

        val result = useCase(id = "s1", name = "   ")

        assertEquals(CreateExchangeRateSourceUseCase.Result.BlankName, result)
        assertEquals(0, repository.getAll().first().size)
    }
}
