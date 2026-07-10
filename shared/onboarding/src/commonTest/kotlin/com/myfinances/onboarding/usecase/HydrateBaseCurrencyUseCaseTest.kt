package com.myfinances.onboarding.usecase

import com.myfinances.money.BaseCurrencyConfig
import com.myfinances.money.CurrencyCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class HydrateBaseCurrencyUseCaseTest {

    @Test
    fun `invoke applies the persisted base currency to the runtime holder`() = runTest {
        val repository = FakeOnboardingStateRepository(initialBaseCurrency = CurrencyCode("EUR"))
        val baseCurrencyConfig = BaseCurrencyConfig(initialCurrency = CurrencyCode("USD"))
        val useCase = HydrateBaseCurrencyUseCase(repository, baseCurrencyConfig)

        useCase()

        assertEquals(CurrencyCode("EUR"), baseCurrencyConfig.baseCurrency)
    }

    @Test
    fun `invoke leaves the runtime holder unchanged when no base currency has been persisted`() = runTest {
        val repository = FakeOnboardingStateRepository(initialBaseCurrency = null)
        val baseCurrencyConfig = BaseCurrencyConfig(initialCurrency = CurrencyCode("USD"))
        val useCase = HydrateBaseCurrencyUseCase(repository, baseCurrencyConfig)

        useCase()

        assertEquals(CurrencyCode("USD"), baseCurrencyConfig.baseCurrency)
    }
}
