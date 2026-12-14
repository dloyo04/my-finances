package com.myfinances.feature.reports.di

import com.myfinances.feature.reports.ReportsViewModel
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
        )
    }
}
