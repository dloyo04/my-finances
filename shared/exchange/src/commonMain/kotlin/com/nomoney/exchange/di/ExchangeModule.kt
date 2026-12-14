package com.nomoney.exchange.di

import com.nomoney.exchange.db.ExchangeDatabase
import com.nomoney.exchange.db.RoomExchangeRateQuoteRepository
import com.nomoney.exchange.db.RoomExchangeRateSourceRepository
import com.nomoney.exchange.domain.ExchangeRateService
import com.nomoney.exchange.domain.ExchangeRateSourceSeeder
import com.nomoney.exchange.domain.RateComparisonService
import com.nomoney.exchange.domain.RateFreshnessPolicy
import com.nomoney.exchange.repository.ExchangeRateQuoteRepository
import com.nomoney.exchange.repository.ExchangeRateSourceRepository
import com.nomoney.exchange.sync.ExchangeRateSyncManager
import com.nomoney.exchange.usecase.ArchiveExchangeRateSourceUseCase
import com.nomoney.exchange.usecase.ConvertMoneyUseCase
import com.nomoney.exchange.usecase.CreateExchangeRateSourceUseCase
import com.nomoney.exchange.usecase.EditExchangeRateSourceUseCase
import com.nomoney.exchange.usecase.RecordExchangeRateQuoteUseCase
import com.nomoney.exchange.usecase.ScheduleExchangeRateSyncUseCase
import org.koin.dsl.module

/**
 * Koin module for the exchange-rate capability.
 *
 * Wires the Room-backed repository adapters against the [ExchangeDatabase] singleton,
 * which is provided by the platform-specific factory (see androidMain
 * `exchangeAndroidModule`). Also wires the pure conversion service, the default-source
 * seeder, the exchange-rate use cases, and the sync manager (which itself depends on
 * androidMain-provided [com.nomoney.exchange.sync.NetworkMonitor] and
 * [com.nomoney.exchange.sync.ExchangeRateNetworkPort] bindings).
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
