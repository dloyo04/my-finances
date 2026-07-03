package com.myfinances.exchange.usecase

import com.myfinances.exchange.domain.ExchangeRateSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ArchiveExchangeRateSourceUseCaseTest {

    @Test
    fun `archiving an existing source marks it archived`() = runTest {
        val repository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "s1", name = "BCV")),
        )
        val useCase = ArchiveExchangeRateSourceUseCase(repository)

        val result = useCase("s1")

        assertEquals(ArchiveExchangeRateSourceUseCase.Result.Archived, result)
        assertNotNull(repository.getById("s1")?.archivedAt)
    }

    @Test
    fun `archiving a missing source returns SourceNotFound instead of silently no-op`() = runTest {
        val repository = FakeExchangeRateSourceRepository()
        val useCase = ArchiveExchangeRateSourceUseCase(repository)

        val result = useCase("missing")

        assertEquals(ArchiveExchangeRateSourceUseCase.Result.SourceNotFound, result)
    }
}
