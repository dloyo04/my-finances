package com.myfinances.exchange.domain

import com.myfinances.exchange.usecase.FakeExchangeRateSourceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ExchangeRateSourceSeederTest {

    @Test
    fun `seeding an empty repository inserts the full default set`() = runTest {
        val repository = FakeExchangeRateSourceRepository()
        val seeder = ExchangeRateSourceSeeder(repository)

        seeder.seedIfEmpty()

        val seeded = repository.getAll().first()
        assertEquals(DefaultExchangeRateSources.all().size, seeded.size)
    }

    @Test
    fun `seeding twice does not duplicate sources`() = runTest {
        val repository = FakeExchangeRateSourceRepository()
        val seeder = ExchangeRateSourceSeeder(repository)

        seeder.seedIfEmpty()
        seeder.seedIfEmpty()

        assertEquals(DefaultExchangeRateSources.all().size, repository.getAll().first().size)
    }

    @Test
    fun `seeding a repository that already has a source does nothing`() = runTest {
        val repository = FakeExchangeRateSourceRepository(
            listOf(ExchangeRateSource(id = "custom", name = "Custom Source")),
        )
        val seeder = ExchangeRateSourceSeeder(repository)

        seeder.seedIfEmpty()

        assertEquals(1, repository.getAll().first().size)
    }
}
