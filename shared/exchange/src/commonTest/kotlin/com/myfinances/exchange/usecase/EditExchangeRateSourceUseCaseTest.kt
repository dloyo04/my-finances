package com.myfinances.exchange.usecase

import com.myfinances.exchange.domain.ExchangeRateSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EditExchangeRateSourceUseCaseTest {

    @Test
    fun `editing an existing source updates its name and note`() = runTest {
        val repository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "s1", name = "BCV")),
        )
        val useCase = EditExchangeRateSourceUseCase(repository)

        val result = useCase(sourceId = "s1", name = "BCV Oficial", note = "Renamed")

        assertEquals(EditExchangeRateSourceUseCase.Result.Updated, result)
        assertEquals("BCV Oficial", repository.getById("s1")?.name)
        assertEquals("Renamed", repository.getById("s1")?.note)
    }

    @Test
    fun `editing a missing source returns SourceNotFound`() = runTest {
        val repository = FakeExchangeRateSourceRepository()
        val useCase = EditExchangeRateSourceUseCase(repository)

        val result = useCase(sourceId = "missing", name = "New")

        assertEquals(EditExchangeRateSourceUseCase.Result.SourceNotFound, result)
    }

    @Test
    fun `editing with a blank name returns BlankName and does not persist`() = runTest {
        val repository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "s1", name = "BCV")),
        )
        val useCase = EditExchangeRateSourceUseCase(repository)

        val result = useCase(sourceId = "s1", name = "   ")

        assertEquals(EditExchangeRateSourceUseCase.Result.BlankName, result)
        assertEquals("BCV", repository.getById("s1")?.name)
    }
}
