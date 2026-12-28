package com.nomoney.feature.reports.di

import com.nomoney.feature.reports.ReportsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val reportsFeatureModule = module {
    viewModel {
        ReportsViewModel(
            ledgerEntryRepository = get(),
            categoryRepository = get(),
            accountRepository = get(),
            profileRepository = get(),
            activeProfileConfig = get(),
            baseCurrencyConfig = get(),
            profitAndLossService = get(),
            cashFlowService = get(),
            debtRepository = get(),
            balanceForecastLoader = getOrNull(),
        )
    }
}
