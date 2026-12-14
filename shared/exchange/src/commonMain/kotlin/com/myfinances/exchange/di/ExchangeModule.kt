package com.myfinances.exchange.di

import com.myfinances.exchange.db.ExchangeDatabase
import com.myfinances.exchange.db.RoomExchangeRateQuoteRepository
import com.myfinances.exchange.db.RoomExchangeRateSourceRepository
import com.myfinances.exchange.domain.ExchangeRateService
import com.myfinances.exchange.domain.ExchangeRateSourceSeeder
import com.myfinances.exchange.domain.RateComparisonService
import com.myfinances.exchange.domain.RateFreshnessPolicy
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.exchange.repository.ExchangeRateSourceRepository
import com.myfinances.exchange.sync.ExchangeRateSyncManager
import com.myfinances.exchange.usecase.ArchiveExchangeRateSourceUseCase
import com.myfinances.exchange.usecase.ConvertMoneyUseCase
import com.myfinances.exchange.usecase.CreateExchangeRateSourceUseCase
import com.myfinances.exchange.usecase.EditExchangeRateSourceUseCase
import com.myfinances.exchange.usecase.RecordExchangeRateQuoteUseCase
import com.myfinances.exchange.usecase.ScheduleExchangeRateSyncUseCase
import org.koin.dsl.module

/**
 * Koin module for the exchange-rate capability.
 *
 * Wires the Room-backed repository adapters against the [ExchangeDatabase] singleton,
 * which is provided by the platform-specific factory (see androidMain
 * `exchangeAndroidModule`). Also wires the pure conversion service, the default-source
 * seeder, the exchange-rate use cases, and the sync manager (which itself depends on
 * androidMain-provided [com.myfinances.exchange.sync.NetworkMonitor] and
 * [com.myfinances.exchange.sync.ExchangeRateNetworkPort] bindings).
 */
val exchangeModule = module {
    single<ExchangeRateSourceRepository> {
        RoomExchangeRateSourceRepository(get<ExchangeDatabase>().exchangeRateSourceDao())
    }
    single<ExchangeRateQuoteRepository> {
        RoomExchangeRateQuoteRepository(get<ExchangeDatabase>().exchangeRateQuoteDao())
    }
    single { ExchangeRateService() }
    single { ExchangeRateSourceSeeder(get()) }
    single { RateFreshnessPolicy() }
    single { RateComparisonService() }
    single { ExchangeRateSyncManager(get(), get(), get(), sourceSeeder = get()) }

    factory { CreateExchangeRateSourceUseCase(get()) }
    factory { EditExchangeRateSourceUseCase(get()) }
    factory { ArchiveExchangeRateSourceUseCase(get()) }
    factory { RecordExchangeRateQuoteUseCase(get(), get()) }
    factory { ConvertMoneyUseCase(get(), get()) }
    factory { ScheduleExchangeRateSyncUseCase(get()) }
}
